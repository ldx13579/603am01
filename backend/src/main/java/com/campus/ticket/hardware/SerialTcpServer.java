package com.campus.ticket.hardware;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@ConditionalOnProperty(name = "hardware.scanner.enabled", havingValue = "true", matchIfMissing = false)
public class SerialTcpServer {
    private static final Logger log = LoggerFactory.getLogger(SerialTcpServer.class);

    @Value("${hardware.scanner.port:9600}")
    private int port;

    @Value("${hardware.scanner.thread-pool-size:4}")
    private int threadPoolSize;

    private final HardwareCheckinClient checkinClient;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private ServerSocket serverSocket;
    private ExecutorService executorService;
    private Thread acceptThread;

    public SerialTcpServer(HardwareCheckinClient checkinClient) {
        this.checkinClient = checkinClient;
    }

    @PostConstruct
    public void start() {
        executorService = Executors.newFixedThreadPool(threadPoolSize);
        running.set(true);
        acceptThread = new Thread(this::acceptConnections, "scanner-tcp-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        log.info("串口模拟TCP服务端启动, 端口: {}, 线程池: {}", port, threadPoolSize);
    }

    @PreDestroy
    public void stop() {
        running.set(false);
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            log.warn("关闭ServerSocket异常: {}", e.getMessage());
        }
        if (executorService != null) {
            executorService.shutdownNow();
        }
        log.info("串口模拟TCP服务端已停止");
    }

    private void acceptConnections() {
        try {
            serverSocket = new ServerSocket(port);
            while (running.get()) {
                Socket client = serverSocket.accept();
                client.setSoTimeout(30000);
                log.info("扫码枪连接: {}", client.getRemoteSocketAddress());
                executorService.submit(() -> handleClient(client));
            }
        } catch (IOException e) {
            if (running.get()) {
                log.error("TCP服务端异常: {}", e.getMessage());
            }
        }
    }

    private void handleClient(Socket client) {
        try (InputStream in = client.getInputStream();
             OutputStream out = client.getOutputStream()) {
            byte[] buffer = new byte[1024];
            int offset = 0;
            int bytesRead;
            while ((bytesRead = in.read(buffer, offset, buffer.length - offset)) != -1) {
                offset += bytesRead;
                int frameEnd = ScannerProtocolDecoder.findFrameEnd(buffer, offset);
                while (frameEnd > 0) {
                    try {
                        String orderNo = ScannerProtocolDecoder.decode(buffer, frameEnd);
                        log.info("接收扫码数据: {}", orderNo);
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
                    } catch (IllegalArgumentException e) {
                        log.warn("帧解析失败: {}", e.getMessage());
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
            log.info("扫码枪断开: {}", e.getMessage());
        } finally {
            try { client.close(); } catch (IOException ignored) {}
        }
    }
}
