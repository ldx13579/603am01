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

        System.out.println("=== 扫码枪模拟客户端 ===");
        System.out.println("连接到: " + host + ":" + port);

        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {

            socket.setSoTimeout(5000);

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
            System.out.println("\n=== 模拟完成 ===");
        } catch (Exception e) {
            System.err.println("连接失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
