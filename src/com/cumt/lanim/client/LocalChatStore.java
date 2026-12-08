package com.cumt.lanim.client;

import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.util.Crypto;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 客户端本地聊天记录存储。每个登录账号一个数据文件，保存在 history 目录下。
 * 记录采用“长度 + ChatDeliver 负载”的顺序追加，支持按会话读取和关键词检索。
 */
public class LocalChatStore {

    private final Path file;
    private final String username;
    private final Object lock = new Object();

    public LocalChatStore(String username) {
        this.username = username == null ? "" : username;
        try {
            Path dir = Paths.get("history");
            Files.createDirectories(dir);
            String name = Crypto.sha256Hex(username == null ? "unknown" : username).substring(0, 16);
            this.file = dir.resolve(name + ".dat");
        } catch (IOException e) {
            throw new IllegalStateException("无法创建聊天记录目录", e);
        }
    }

    /** 追加一条聊天消息。 */
    public void append(ChatDeliver message) {
        if (message == null) {
            return;
        }
        byte[] payload = message.toBytes();
        synchronized (lock) {
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(file,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND))) {
                out.writeInt(payload.length);
                out.write(payload);
            } catch (IOException e) {
                System.err.println("写入聊天记录失败: " + e.getMessage());
            }
        }
    }

    /** 读取全部记录，文件损坏时返回已读出的部分。 */
    public List<ChatDeliver> readAll() {
        List<ChatDeliver> list = new ArrayList<>();
        synchronized (lock) {
            if (!Files.exists(file)) {
                return list;
            }
            try (DataInputStream in = new DataInputStream(Files.newInputStream(file))) {
                while (true) {
                    int length = in.readInt();
                    if (length <= 0 || length > 1024 * 1024) {
                        break;
                    }
                    byte[] data = new byte[length];
                    in.readFully(data);
                    list.add(ChatDeliver.from(com.cumt.lanim.common.Codec.reader(data)));
                }
            } catch (EOFException ignored) {
                // 正常结束
            } catch (Exception e) {
                System.err.println("读取聊天记录失败: " + e.getMessage());
            }
        }
        return list;
    }

    /** 某个私聊会话的最近 limit 条记录（按时间正序）。 */
    public List<ChatDeliver> privateHistory(String peer, int limit) {
        if (peer == null) {
            return new ArrayList<>();
        }
        List<ChatDeliver> all = readAll();
        List<ChatDeliver> result = new ArrayList<>();
        for (ChatDeliver m : all) {
            if (m.isGroup()) {
                continue;
            }
            if (peer.equals(username)) {
                // “我的收藏”只包含自己发给自己的消息，不能把发给别人的消息算进来
                if (m.getFrom().equals(username) && m.getTo().equals(username)) {
                    result.add(m);
                }
            } else if (m.getFrom().equals(peer) || m.getTo().equals(peer)) {
                result.add(m);
            }
        }
        return tail(result, limit);
    }

    /** 群聊最近 limit 条记录（按时间正序）。 */
    public List<ChatDeliver> groupHistory(int limit) {
        List<ChatDeliver> result = new ArrayList<>();
        for (ChatDeliver m : readAll()) {
            if (m.isGroup()) {
                result.add(m);
            }
        }
        return tail(result, limit);
    }

    /** 最近私聊会话列表，按最后消息时间倒序。 */
    public List<Conversation> conversations() {
        Map<String, ChatDeliver> latest = new LinkedHashMap<>();
        for (ChatDeliver m : readAll()) {
            if (m.isGroup()) {
                continue;
            }
            String peer = m.getFrom().equals(username) ? m.getTo() : m.getFrom();
            latest.put(peer, m);
        }
        List<Conversation> list = new ArrayList<>();
        for (Map.Entry<String, ChatDeliver> e : latest.entrySet()) {
            list.add(new Conversation(e.getKey(), e.getValue()));
        }
        list.sort(Comparator.comparingLong((Conversation c) -> c.last.getTime()).reversed());
        return list;
    }

    /** 关键词搜索，scope：0 全部、1 私聊、2 群聊。 */
    public List<ChatDeliver> search(String keyword, int scope, int limit) {
        String key = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<ChatDeliver> result = new ArrayList<>();
        for (ChatDeliver m : readAll()) {
            if (scope == 1 && m.isGroup()) {
                continue;
            }
            if (scope == 2 && !m.isGroup()) {
                continue;
            }
            if (!key.isEmpty() && !m.getContent().toLowerCase(Locale.ROOT).contains(key)) {
                continue;
            }
            result.add(m);
        }
        result.sort(Comparator.comparingLong(ChatDeliver::getTime).reversed());
        if (result.size() > limit) {
            return new ArrayList<>(result.subList(0, limit));
        }
        return result;
    }

    public String getUsername() {
        return username;
    }

    public static String formatTime(long time) {
        return new SimpleDateFormat("MM-dd HH:mm").format(new Date(time));
    }

    private List<ChatDeliver> tail(List<ChatDeliver> list, int limit) {
        if (list.size() <= limit) {
            return new ArrayList<>(list);
        }
        return new ArrayList<>(list.subList(list.size() - limit, list.size()));
    }

    /** 最近会话。 */
    public static class Conversation {
        private final String peer;
        private final ChatDeliver last;

        public Conversation(String peer, ChatDeliver last) {
            this.peer = peer;
            this.last = last;
        }

        public String getPeer() {
            return peer;
        }

        public ChatDeliver getLast() {
            return last;
        }

        @Override
        public String toString() {
            String preview = last.getContent().replace('\n', ' ');
            if (preview.length() > 18) {
                preview = preview.substring(0, 18) + "…";
            }
            return peer + "  " + preview;
        }
    }
}
