package com.campus.ticket.hardware;

import com.campus.ticket.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@ConditionalOnProperty(name = "hardware.scanner.enabled", havingValue = "true", matchIfMissing = false)
public class SerialTcpServer {
    private static final Logger log = LoggerFactory.getLogger(SerialTcpServer.class);

    private static final long INITIAL_RETRY_INTERVAL_MS = 1000;
    private static final long MAX_RETRY_INTERVAL_MS = 30000;
    private static final double BACKOFF_MULTIPLIER = 2.0;
    private static final int MAX_RETRY_ATTEMPTS = 10;
    private static final int ALERT_THRESHOLD = 5;

    @Value("${hardware.scanner.ports:9600,9601,9602}")
    private String portsConfig;

    @Value("${hardware.scanner.thread-pool-size:8}")
    private int threadPoolSize;

    @Autowired(required = false)
    private NotificationService notificationService;

    private final HardwareCheckinClient checkinClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final List<ServerSocket> serverSockets = new ArrayList<>();
    private final List<Thread> acceptThreads = new ArrayList<>();
    private final ConcurrentHashMap<String, ClientSession> activeSessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, PortStatus> portStatuses = new ConcurrentHashMap<>();
    private final AtomicInteger connectionCounter = new AtomicInteger(0);
    private ExecutorService executorService;

    public SerialTcpServer(HardwareCheckinClient checkinClient) {
        this.checkinClient = checkinClient;
    }

    @PostConstruct
    public void start() {
        executorService = Executors.newFixedThreadPool(threadPoolSize);
        running.set(true);

        String[] ports = portsConfig.split(",");
        for (String portStr : ports) {
            int port = Integer.parseInt(portStr.trim());
            portStatuses.put(port, new PortStatus(port));
            Thread t = new Thread(() -> startListenerWithReconnect(port), "scanner-tcp-port-" + port);
            t.setDaemon(true);
            t.start();
            acceptThreads.add(t);
        }
        log.info("串口模拟TCP服务端启动, 监听端口: {}, 线程池: {}", portsConfig, threadPoolSize);
    }

    @PreDestroy
    public void stop() {
        running.set(false);
        for (ServerSocket ss : serverSockets) {
            try {
                if (ss != null && !ss.isClosed()) ss.close();
            } catch (IOException ignored) {}
        }
        activeSessions.values().forEach(ClientSession::close);
        activeSessions.clear();
        if (executorService != null) {
            executorService.shutdownNow();
        }
        log.info("串口模拟TCP服务端已停止, 关闭所有端口监听");
    }

    private void startListenerWithReconnect(int port) {
        PortStatus status = portStatuses.get(port);
        int retryCount = 0;
        long retryInterval = INITIAL_RETRY_INTERVAL_MS;

        while (running.get()) {
            if (status.isPaused()) {
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                continue;
            }

            try {
                ServerSocket ss = new ServerSocket(port);
                synchronized (serverSockets) {
                    serverSockets.add(ss);
                }
                log.info("端口 {} 监听就绪 (重试次数: {})", port, retryCount);
                retryCount = 0;
                retryInterval = INITIAL_RETRY_INTERVAL_MS;
                status.markHealthy();

                acceptConnections(ss, port);
            } catch (IOException e) {
                if (!running.get()) break;

                retryCount++;
                status.incrementFailureCount();

                if (retryCount >= ALERT_THRESHOLD && !status.isAlerted()) {
                    triggerAlert(port, retryCount, e.getMessage());
                    status.markAlerted();
                }

                if (retryCount >= MAX_RETRY_ATTEMPTS) {
                    log.error("端口 {} 重连已达最大次数 {}, 暂停重试等待人工介入", port, MAX_RETRY_ATTEMPTS);
                    status.pause("重连失败达到阈值, 时间: " + LocalDateTime.now());
                    triggerMaxRetryAlert(port);
                    continue;
                }

                log.warn("端口 {} 监听异常, {}ms 后第 {} 次重连: {}",
                        port, retryInterval, retryCount, e.getMessage());
                try {
                    Thread.sleep(retryInterval);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
                retryInterval = Math.min((long) (retryInterval * BACKOFF_MULTIPLIER), MAX_RETRY_INTERVAL_MS);
            }
        }
    }

    private void triggerAlert(int port, int retryCount, String errorMsg) {
        log.error("[ALERT] 端口 {} 连续重连失败 {} 次: {}", port, retryCount, errorMsg);
        if (notificationService != null) {
            notificationService.notifyUser(1L, "HARDWARE_ALERT",
                    "扫码设备连接告警",
                    "端口 " + port + " 连续重连失败 " + retryCount + " 次，错误: " + errorMsg + "，请检查硬件连接。");
        }
    }

    private void triggerMaxRetryAlert(int port) {
        log.error("[CRITICAL] 端口 {} 已暂停监听, 等待人工介入恢复", port);
        if (notificationService != null) {
            notificationService.notifyUser(1L, "HARDWARE_CRITICAL",
                    "扫码设备监听已暂停",
                    "端口 " + port + " 重连失败达到阈值(" + MAX_RETRY_ATTEMPTS + "次)，已暂停重试。"
                    + "请检查设备后调用 /api/health/scanner/resume/" + port + " 恢复。");
        }
    }

    public void resumePort(int port) {
        PortStatus status = portStatuses.get(port);
        if (status != null && status.isPaused()) {
            status.resume();
            log.info("端口 {} 已手动恢复监听", port);
        }
    }

    private void acceptConnections(ServerSocket ss, int port) throws IOException {
        try {
            while (running.get()) {
                Socket client = ss.accept();
                client.setSoTimeout(30000);
                String sessionId = "dev-" + connectionCounter.incrementAndGet();
                log.info("扫码设备连接: {} (端口:{}, 会话:{})", client.getRemoteSocketAddress(), port, sessionId);
                executorService.submit(() -> handleClientWithReconnect(client, sessionId, port));
            }
        } finally {
            if (!ss.isClosed()) ss.close();
        }
    }

    private void handleClientWithReconnect(Socket client, String sessionId, int port) {
        ClientSession session = new ClientSession(sessionId, port, client);
        activeSessions.put(sessionId, session);

        try (InputStream in = client.getInputStream();
             OutputStream out = client.getOutputStream()) {
            byte[] buffer = new byte[1024];
            int offset = 0;
            int bytesRead;

            while ((bytesRead = in.read(buffer, offset, buffer.length - offset)) != -1) {
                offset += bytesRead;
                session.updateLastActiveTime();

                int frameEnd = ScannerProtocolDecoder.findFrameEnd(buffer, offset);
                while (frameEnd > 0) {
                    try {
                        String orderNo = ScannerProtocolDecoder.decode(buffer, frameEnd);
                        log.info("[{}] 接收扫码数据: {}", sessionId, orderNo);
                        HardwareCheckinClient.CheckinResult result = checkinClient.processCheckin(orderNo);
                        if (result.isSuccess()) {
                            out.write(ScannerProtocolDecoder.ACK);
                            out.write(result.getMessage().getBytes(StandardCharsets.UTF_8));
                        } else {
                            out.write(ScannerProtocolDecoder.NAK);
                            out.write(result.getMessage().getBytes(StandardCharsets.UTF_8));
                        }
                        out.write('\n');
                        out.flush();
                        session.incrementProcessedCount();
                    } catch (IllegalArgumentException e) {
                        log.warn("[{}] 帧解析失败: {}", sessionId, e.getMessage());
                        out.write(ScannerProtocolDecoder.NAK);
                        out.write(e.getMessage().getBytes(StandardCharsets.UTF_8));
                        out.write('\n');
                        out.flush();
                    }
                    System.arraycopy(buffer, frameEnd, buffer, 0, offset - frameEnd);
                    offset -= frameEnd;
                    frameEnd = ScannerProtocolDecoder.findFrameEnd(buffer, offset);
                }
            }
        } catch (IOException e) {
            log.info("[{}] 设备断开 (端口:{}): {}", sessionId, port, e.getMessage());
        } finally {
            activeSessions.remove(sessionId);
            try { client.close(); } catch (IOException ignored) {}
            log.info("[{}] 会话结束, 共处理 {} 条签到", sessionId, session.getProcessedCount());
        }
    }

    public int getActiveSessionCount() {
        return activeSessions.size();
    }

    public List<String> getActiveSessionIds() {
        return new ArrayList<>(activeSessions.keySet());
    }

    public Map<Integer, PortStatus> getPortStatuses() {
        return new ConcurrentHashMap<>(portStatuses);
    }

    public static class PortStatus {
        private final int port;
        private volatile boolean paused = false;
        private volatile boolean alerted = false;
        private volatile String pauseReason;
        private final AtomicInteger failureCount = new AtomicInteger(0);
        private volatile LocalDateTime lastFailureTime;

        PortStatus(int port) { this.port = port; }

        public int getPort() { return port; }
        public boolean isPaused() { return paused; }
        public boolean isAlerted() { return alerted; }
        public String getPauseReason() { return pauseReason; }
        public int getFailureCount() { return failureCount.get(); }
        public LocalDateTime getLastFailureTime() { return lastFailureTime; }

        void pause(String reason) { this.paused = true; this.pauseReason = reason; }
        void resume() { this.paused = false; this.alerted = false; this.failureCount.set(0); this.pauseReason = null; }
        void markAlerted() { this.alerted = true; }
        void markHealthy() { this.failureCount.set(0); this.alerted = false; }
        void incrementFailureCount() { failureCount.incrementAndGet(); lastFailureTime = LocalDateTime.now(); }
    }

    static class ClientSession {
        private final String sessionId;
        private final int port;
        private final Socket socket;
        private volatile long lastActiveTime;
        private final AtomicInteger processedCount = new AtomicInteger(0);

        ClientSession(String sessionId, int port, Socket socket) {
            this.sessionId = sessionId;
            this.port = port;
            this.socket = socket;
            this.lastActiveTime = System.currentTimeMillis();
        }

        void updateLastActiveTime() { this.lastActiveTime = System.currentTimeMillis(); }
        void incrementProcessedCount() { processedCount.incrementAndGet(); }
        int getProcessedCount() { return processedCount.get(); }

        void close() {
            try { if (!socket.isClosed()) socket.close(); } catch (IOException ignored) {}
        }
    }
}
