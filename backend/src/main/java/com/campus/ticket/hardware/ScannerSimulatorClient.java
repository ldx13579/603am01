package com.campus.ticket.hardware;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ScannerSimulatorClient {

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 9600;
        String[] testOrders = args.length > 2 ? new String[]{args[2]} :
                new String[]{"ORD20260101000001", "ORD20260101000002", "INVALID_ORDER"};
        boolean reconnect = args.length > 3 && "reconnect".equals(args[3]);

        System.out.println("=== 扫码枪模拟客户端 ===");
        System.out.println("连接到: " + host + ":" + port);
        System.out.println("重连模式: " + (reconnect ? "启用" : "禁用"));

        if (reconnect) {
            runWithReconnect(host, port, testOrders);
        } else {
            runOnce(host, port, testOrders);
        }
    }

    private static void runOnce(String host, int port, String[] testOrders) {
        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {

            socket.setSoTimeout(5000);
            sendOrders(out, in, testOrders);
            System.out.println("\n=== 模拟完成 ===");
        } catch (Exception e) {
            System.err.println("连接失败: " + e.getMessage());
        }
    }

    private static void runWithReconnect(String host, int port, String[] testOrders) {
        long retryInterval = 1000;
        long maxRetryInterval = 30000;
        int attempt = 0;

        while (attempt < 10) {
            try (Socket socket = new Socket(host, port);
                 OutputStream out = socket.getOutputStream();
                 InputStream in = socket.getInputStream()) {

                socket.setSoTimeout(5000);
                System.out.println("连接成功 (第 " + (attempt + 1) + " 次尝试)");
                retryInterval = 1000;
                attempt = 0;

                sendOrders(out, in, testOrders);
                System.out.println("\n=== 数据发送完成 ===");
                return;
            } catch (Exception e) {
                attempt++;
                System.err.println("连接失败 (第 " + attempt + " 次), " + retryInterval + "ms 后重试: " + e.getMessage());
                try {
                    Thread.sleep(retryInterval);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                retryInterval = Math.min((long) (retryInterval * 2.0), maxRetryInterval);
            }
        }
        System.err.println("已达最大重试次数, 放弃连接");
    }

    private static void sendOrders(OutputStream out, InputStream in, String[] testOrders) throws Exception {
        for (String orderNo : testOrders) {
            System.out.println("\n发送扫码数据: " + orderNo);
            byte[] frame = ScannerProtocolDecoder.encode(orderNo);
            out.write(frame);
            out.flush();

            Thread.sleep(500);

            byte[] response = new byte[512];
            int len = in.read(response);
            if (len > 0) {
                byte status = response[0];
                String message = new String(response, 1, len - 2, StandardCharsets.UTF_8);
                if (status == ScannerProtocolDecoder.ACK) {
                    System.out.println("  -> ACK: " + message);
                } else {
                    System.out.println("  -> NAK: " + message);
                }
            }
            Thread.sleep(1000);
        }
    }
}
