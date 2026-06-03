package com.campus.ticket.hardware;

import java.nio.charset.StandardCharsets;

public class ScannerProtocolDecoder {
    public static final byte STX = 0x02;
    public static final byte ETX = 0x03;
    public static final byte ACK = 0x06;
    public static final byte NAK = 0x15;

    public static String decode(byte[] buffer, int length) {
        if (length < 5) {
            throw new IllegalArgumentException("帧长度不足");
        }
        if (buffer[0] != STX) {
            throw new IllegalArgumentException("无效起始符");
        }
        int dataLen = ((buffer[1] & 0xFF) << 8) | (buffer[2] & 0xFF);
        int expectedLen = dataLen + 5;
        if (length < expectedLen) {
            throw new IllegalArgumentException("数据不完整");
        }
        if (buffer[3 + dataLen] != ETX) {
            throw new IllegalArgumentException("无效结束符");
        }
        byte checksum = buffer[expectedLen - 1];
        byte calculated = 0;
        for (int i = 0; i < expectedLen - 1; i++) {
            calculated ^= buffer[i];
        }
        if (checksum != calculated) {
            throw new IllegalArgumentException("校验和错误");
        }
        return new String(buffer, 3, dataLen, StandardCharsets.UTF_8);
    }

    public static byte[] encode(String orderNo) {
        byte[] data = orderNo.getBytes(StandardCharsets.UTF_8);
        int frameLen = data.length + 5;
        byte[] frame = new byte[frameLen];
        frame[0] = STX;
        frame[1] = (byte) ((data.length >> 8) & 0xFF);
        frame[2] = (byte) (data.length & 0xFF);
        System.arraycopy(data, 0, frame, 3, data.length);
        frame[3 + data.length] = ETX;
        byte checksum = 0;
        for (int i = 0; i < frameLen - 1; i++) {
            checksum ^= frame[i];
        }
        frame[frameLen - 1] = checksum;
        return frame;
    }

    public static int findFrameEnd(byte[] buffer, int length) {
        if (length < 5 || buffer[0] != STX) return -1;
        int dataLen = ((buffer[1] & 0xFF) << 8) | (buffer[2] & 0xFF);
        int expectedLen = dataLen + 5;
        if (length >= expectedLen) return expectedLen;
        return -1;
    }
}
