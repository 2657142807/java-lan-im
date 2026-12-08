package com.cumt.lanim.server;

import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.common.Codec;
import com.cumt.lanim.common.Protocol;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 离线消息存储。每个用户一个数据文件，登录成功后一次性投递并清空。
 */
public class OfflineStore {

    private final Path dir;

    public OfflineStore(String dataDir) throws IOException {
        this.dir = Paths.get(dataDir, "offline");
        Files.createDirectories(dir);
    }

    /** 追加一条离线消息，返回 false 表示对方离线队列已满。 */
    public synchronized boolean append(String username, ChatDeliver message) {
        Path file = fileOf(username);
        List<ChatDeliver> messages = read(file, username);
        if (messages.size() >= Protocol.MAX_OFFLINE_MESSAGES) {
            return false;
        }
        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(file,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND))) {
            byte[] from = message.getFrom().getBytes(StandardCharsets.UTF_8);
            byte[] content = message.getContent().getBytes(StandardCharsets.UTF_8);
            out.writeInt(from.length);
            out.write(from);
            out.writeLong(message.getTime());
            out.writeInt(content.length);
            out.write(content);
            out.writeBoolean(message.isOffline());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** 读取并清空某用户的全部离线消息。 */
    public synchronized List<ChatDeliver> drain(String username) {
        Path file = fileOf(username);
        List<ChatDeliver> messages = read(file, username);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // 删除失败时保留文件，下次登录可能重复投递，记录日志即可
        }
        return messages;
    }

    public int count(String username) {
        return read(fileOf(username), username).size();
    }

    private List<ChatDeliver> read(Path file, String username) {
        List<ChatDeliver> messages = new ArrayList<>();
        if (!Files.exists(file)) {
            return messages;
        }
        try (DataInputStream in = new DataInputStream(Files.newInputStream(file))) {
            while (true) {
                byte[] from = new byte[in.readInt()];
                in.readFully(from);
                long time = in.readLong();
                byte[] content = new byte[in.readInt()];
                in.readFully(content);
                boolean offline = in.readBoolean();
                messages.add(new ChatDeliver(ChatDeliver.SCOPE_PRIVATE,
                        new String(from, StandardCharsets.UTF_8), username,
                        new String(content, StandardCharsets.UTF_8), time, true));
            }
        } catch (EOFException eof) {
            // 正常结束
        } catch (IOException e) {
            // 文件损坏时丢弃剩余内容，避免影响登录
        }
        return messages;
    }

    private Path fileOf(String username) {
        String safe = Codec.writer().str(username).bytes().length + "_" + Integer.toHexString(username.hashCode());
        return dir.resolve(safe + ".dat");
    }
}
