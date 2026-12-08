package com.cumt.lanim.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 口令与文件摘要工具。
 *
 * <p>口令不直接传输：注册时客户端生成随机盐，保存 H = SHA-256(salt || password)；
 * 登录时服务端下发随机挑战，客户端返回 SHA-256(H || challenge)，服务端比对。
 * 这样即使抓包也拿不到口令，重放旧的响应也无法通过新的挑战。</p>
 */
public final class Crypto {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Crypto() {
    }

    public static String randomHex(int bytes) {
        byte[] data = new byte[bytes];
        RANDOM.nextBytes(data);
        return toHex(data);
    }

    public static String sha256Hex(String text) {
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256Hex(byte[] data) {
        return toHex(digest("SHA-256").digest(data));
    }

    /** 计算口令验证值 H = SHA-256(hexToBytes(saltHex) || password)。 */
    public static String passwordVerifier(String saltHex, String password) {
        MessageDigest md = digest("SHA-256");
        md.update(hexToBytes(saltHex));
        md.update(password.getBytes(StandardCharsets.UTF_8));
        return toHex(md.digest());
    }

    /** 计算登录响应 R = SHA-256(hexToBytes(verifierHex) || hexToBytes(challengeHex))。 */
    public static String authResponse(String verifierHex, String challengeHex) {
        MessageDigest md = digest("SHA-256");
        md.update(hexToBytes(verifierHex));
        md.update(hexToBytes(challengeHex));
        return toHex(md.digest());
    }

    /** 流式计算文件 MD5，避免大文件占用内存。 */
    public static String md5Hex(File file) throws IOException {
        MessageDigest md = digest("MD5");
        byte[] buffer = new byte[8192];
        try (InputStream in = new FileInputStream(file)) {
            int n;
            while ((n = in.read(buffer)) != -1) {
                md.update(buffer, 0, n);
            }
        }
        return toHex(md.digest());
    }

    /** 定时比较，降低侧信道泄露风险。 */
    public static boolean safeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    public static String toHex(byte[] data) {
        char[] out = new char[data.length * 2];
        for (int i = 0; i < data.length; i++) {
            int v = data[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }

    public static byte[] hexToBytes(String hex) {
        if (hex == null || (hex.length() & 1) != 0) {
            throw new IllegalArgumentException("非法的十六进制字符串");
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static MessageDigest digest(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM 不支持算法: " + algorithm, e);
        }
    }
}
