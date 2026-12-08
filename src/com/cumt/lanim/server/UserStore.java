package com.cumt.lanim.server;

import com.cumt.lanim.util.Crypto;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 基于本地文件的用户存储。
 *
 * <p>文件每行一条记录：用户名、盐值、口令验证值、注册时间，使用制表符分隔。
 * 服务启动时整体载入内存，注册时追加写入并同步落盘。</p>
 */
public class UserStore {

    /** 用户名：2~20 位中文、字母、数字或下划线。 */
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\u4e00-\\u9fa5A-Za-z0-9_]{2,20}$");

    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();
    private final Path file;

    public UserStore(String dataDir) throws IOException {
        Path dir = Paths.get(dataDir);
        Files.createDirectories(dir);
        this.file = dir.resolve("users.db");
        load();
    }

    private void load() throws IOException {
        if (!Files.exists(file)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\t");
                if (parts.length >= 4) {
                    users.put(parts[0], new UserRecord(parts[0], parts[1], parts[2], Long.parseLong(parts[3])));
                }
            }
        }
    }

    /** 注册新用户，成功返回 null，失败返回错误提示。 */
    public synchronized String register(String username, String saltHex, String verifierHex) {
        String name = username == null ? "" : username.trim();
        if (!NAME_PATTERN.matcher(name).matches()) {
            return "用户名须为2~20位中文、字母、数字或下划线";
        }
        if (saltHex == null || saltHex.length() != 32 || verifierHex == null || verifierHex.length() != 64) {
            return "口令参数不合法";
        }
        if (users.containsKey(name)) {
            return "该用户名已被注册";
        }
        UserRecord record = new UserRecord(name, saltHex.toLowerCase(), verifierHex.toLowerCase(), System.currentTimeMillis());
        users.put(name, record);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(record.toLine());
            writer.newLine();
        } catch (IOException e) {
            users.remove(name);
            return "用户数据写入失败，请稍后重试";
        }
        return null;
    }

    public UserRecord find(String username) {
        return username == null ? null : users.get(username.trim());
    }

    public boolean exists(String username) {
        return find(username) != null;
    }

    public int size() {
        return users.size();
    }

    /** 用户记录。 */
    public static class UserRecord {
        private final String username;
        private final String saltHex;
        private final String verifierHex;
        private final long registerTime;

        public UserRecord(String username, String saltHex, String verifierHex, long registerTime) {
            this.username = username;
            this.saltHex = saltHex;
            this.verifierHex = verifierHex;
            this.registerTime = registerTime;
        }

        public String getUsername() {
            return username;
        }

        public String getSaltHex() {
            return saltHex;
        }

        public String getVerifierHex() {
            return verifierHex;
        }

        public long getRegisterTime() {
            return registerTime;
        }

        public String toLine() {
            return username + "\t" + saltHex + "\t" + verifierHex + "\t" + registerTime;
        }
    }

    /** 生成随机盐，供测试或初始化账号使用。 */
    public static String newSalt() {
        return Crypto.randomHex(16);
    }
}
