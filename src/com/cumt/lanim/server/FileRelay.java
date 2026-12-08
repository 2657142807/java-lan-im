package com.cumt.lanim.server;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 文件传输中继表：记录一次传输的双方与文件元数据。 */
public class FileRelay {

    private final Map<String, Transfer> transfers = new ConcurrentHashMap<>();

    public boolean create(String id, String from, String to, String fileName, long size, String md5) {
        if (id == null || id.isEmpty() || transfers.containsKey(id)) {
            return false;
        }
        transfers.put(id, new Transfer(id, from, to, fileName, size, md5));
        return true;
    }

    public Transfer get(String id) {
        return id == null ? null : transfers.get(id);
    }

    public void remove(String id) {
        if (id != null) {
            transfers.remove(id);
        }
    }

    public void removeByUser(String username) {
        transfers.entrySet().removeIf(entry ->
                entry.getValue().from.equals(username) || entry.getValue().to.equals(username));
    }

    /** 清理超时未完成的传输，避免中继表无限增长。 */
    public void cleanup(long timeoutMillis) {
        long now = System.currentTimeMillis();
        transfers.entrySet().removeIf(entry -> now - entry.getValue().lastActive > timeoutMillis);
    }

    public int size() {
        return transfers.size();
    }

    /** 一次传输的上下文。 */
    public static class Transfer {
        private final String id;
        private final String from;
        private final String to;
        private final String fileName;
        private final long size;
        private final String md5;
        private volatile boolean accepted;
        private volatile long lastActive;

        Transfer(String id, String from, String to, String fileName, long size, String md5) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.fileName = fileName;
            this.size = size;
            this.md5 = md5;
            this.lastActive = System.currentTimeMillis();
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public String getFileName() {
            return fileName;
        }

        public long getSize() {
            return size;
        }

        public String getMd5() {
            return md5;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public void setAccepted(boolean accepted) {
            this.accepted = accepted;
            touch();
        }

        public void touch() {
            this.lastActive = System.currentTimeMillis();
        }
    }
}
