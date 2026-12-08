package com.cumt.lanim.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.Arrays;

/**
 * 应用层帧结构：魔数(4B) + 版本(1B) + 类型(1B) + 负载长度(4B) + 负载(NB)。
 *
 * <p>TCP 是字节流协议，单次 read 不保证返回一个完整报文。本类通过“先读定长帧头、再按长度
 * 读满负载”的方式解决粘包与半包问题。</p>
 */
public class Frame {

    private final byte type;
    private final byte[] payload;

    public Frame(byte type, byte[] payload) {
        this.type = type;
        this.payload = payload == null ? new byte[0] : payload;
    }

    public byte getType() {
        return type;
    }

    public byte[] getPayload() {
        return payload;
    }

    /** 将当前帧写入输出流并立即刷新，保证对端及时收到。 */
    public void write(DataOutputStream out) throws IOException {
        out.writeInt(Protocol.MAGIC);
        out.writeByte(Protocol.VERSION);
        out.writeByte(type);
        out.writeInt(payload.length);
        out.write(payload);
        out.flush();
    }

    /**
     * 从输入流读取一帧。连接正常关闭时返回 null；数据不完整或魔数错误时抛出 IOException。
     */
    public static Frame read(DataInputStream in) throws IOException {
        int magic;
        try {
            magic = in.readInt();
        } catch (EOFException eof) {
            return null;
        }
        if (magic != Protocol.MAGIC) {
            throw new IOException("非法的协议魔数: 0x" + Integer.toHexString(magic));
        }
        byte version = in.readByte();
        if (version != Protocol.VERSION) {
            throw new IOException("不支持的协议版本: " + version);
        }
        byte type = in.readByte();
        int length = in.readInt();
        if (length < 0 || length > Protocol.MAX_FRAME_SIZE) {
            throw new IOException("非法的帧长度: " + length);
        }
        byte[] payload = new byte[length];
        in.readFully(payload);
        return new Frame(type, payload);
    }

    @Override
    public String toString() {
        return "Frame{" + MsgType.name(type) + ", " + payload.length + "B}";
    }

    /** 便于调试：返回负载的十六进制摘要。 */
    public String hexPreview(int max) {
        int n = Math.min(max, payload.length);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(String.format("%02X ", payload[i]));
        }
        if (n < payload.length) {
            sb.append("...");
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Frame)) {
            return false;
        }
        Frame other = (Frame) o;
        return type == other.type && Arrays.equals(payload, other.payload);
    }

    @Override
    public int hashCode() {
        return 31 * Byte.hashCode(type) + Arrays.hashCode(payload);
    }
}
