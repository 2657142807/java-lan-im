package com.cumt.lanim.common;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 负载编解码工具。字符串统一采用“长度 + UTF-8 字节”的形式，避免 writeUTF 的 64 KB 限制，
 * 同时保证中文用户名与消息内容不会乱码。
 */
public final class Codec {

    private Codec() {
    }

    public static Writer writer() {
        return new Writer();
    }

    public static Reader reader(byte[] data) {
        return new Reader(data);
    }

    /** 负载写入器。 */
    public static final class Writer {
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream(128);
        private final DataOutputStream out = new DataOutputStream(buffer);

        public Writer b(int value) {
            try {
                out.writeByte(value);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return this;
        }

        public Writer i(int value) {
            try {
                out.writeInt(value);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return this;
        }

        public Writer l(long value) {
            try {
                out.writeLong(value);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return this;
        }

        public Writer raw(byte[] data) {
            try {
                out.write(data);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return this;
        }

        public Writer str(String value) {
            byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
            try {
                out.writeInt(bytes.length);
                out.write(bytes);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return this;
        }

        public byte[] bytes() {
            try {
                out.flush();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return buffer.toByteArray();
        }
    }

    /** 负载读取器。 */
    public static final class Reader {
        private final DataInputStream in;

        public Reader(byte[] data) {
            this.in = new DataInputStream(new ByteArrayInputStream(data));
        }

        public byte b() {
            try {
                return in.readByte();
            } catch (IOException e) {
                throw new IllegalArgumentException("负载长度不足", e);
            }
        }

        public int i() {
            try {
                return in.readInt();
            } catch (IOException e) {
                throw new IllegalArgumentException("负载长度不足", e);
            }
        }

        public long l() {
            try {
                return in.readLong();
            } catch (IOException e) {
                throw new IllegalArgumentException("负载长度不足", e);
            }
        }

        public byte[] raw(int n) {
            byte[] data = new byte[n];
            try {
                in.readFully(data);
            } catch (IOException e) {
                throw new IllegalArgumentException("负载长度不足", e);
            }
            return data;
        }

        public String str() {
            int length = i();
            if (length < 0 || length > Protocol.MAX_FRAME_SIZE) {
                throw new IllegalArgumentException("非法的字符串长度: " + length);
            }
            return new String(raw(length), StandardCharsets.UTF_8);
        }
    }
}
