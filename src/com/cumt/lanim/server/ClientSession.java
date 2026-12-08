package com.cumt.lanim.server;

import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.common.Codec;
import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.common.Frame;
import com.cumt.lanim.common.MsgType;
import com.cumt.lanim.common.Protocol;
import com.cumt.lanim.util.Crypto;
import com.cumt.lanim.util.Log;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * 单个客户端连接的处理线程。完成认证后，按消息类型处理聊天、文件与心跳。
 */
public class ClientSession implements Runnable {

    private static final int STATE_INIT = 0;
    private static final int STATE_WAIT_AUTH = 1;
    private static final int STATE_ONLINE = 2;
    private static final Pattern TRANSFER_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");
    private static final Pattern MD5 = Pattern.compile("^[0-9a-fA-F]{32}$");
    private static final long MAX_FILE_SIZE = 512L * 1024 * 1024;

    private final ImServer server;
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Object sendLock = new Object();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private volatile int state = STATE_INIT;
    private volatile String username;
    private volatile long loginTime;
    private String remoteIp;

    private String pendingName;
    private String pendingVerifier;
    private String challenge;
    private long authDeadline;
    private int authFailures;

    private long rateWindowStart;
    private int rateCount;

    public ClientSession(ImServer server, Socket socket) throws IOException {
        this.server = server;
        this.socket = socket;
        this.in = new DataInputStream(socket.getInputStream());
        this.out = new DataOutputStream(socket.getOutputStream());
        this.remoteIp = socket.getInetAddress().getHostAddress();
    }

    @Override
    public void run() {
        try {
            while (!closed.get()) {
                Frame frame = Frame.read(in);
                if (frame == null) {
                    break;
                }
                handle(frame);
            }
        } catch (IOException e) {
            if (!closed.get()) {
                Log.info("连接中断 " + (username == null ? remoteIp : username) + ": " + e.getMessage());
            }
        } catch (RuntimeException e) {
            Log.error("处理消息异常 " + (username == null ? remoteIp : username) + ": " + e);
        } finally {
            close();
        }
    }

    private void handle(Frame frame) {
        byte type = frame.getType();
        if (type == MsgType.HEARTBEAT) {
            send(new Frame(MsgType.HEARTBEAT_ACK, new byte[0]));
            return;
        }
        if (type == MsgType.LOGOUT) {
            close();
            return;
        }
        if (state != STATE_ONLINE) {
            handleBeforeLogin(type, frame);
            return;
        }
        Codec.Reader reader = Codec.reader(frame.getPayload());
        switch (type) {
            case MsgType.CHAT_PRIVATE_REQ:
                handlePrivateChat(reader);
                break;
            case MsgType.CHAT_GROUP_REQ:
                handleGroupChat(reader);
                break;
            case MsgType.FILE_OFFER:
                handleFileOffer(reader);
                break;
            case MsgType.FILE_ACCEPT:
                handleFileAccept(reader);
                break;
            case MsgType.FILE_CHUNK:
                handleFileChunk(reader);
                break;
            case MsgType.FILE_COMPLETE:
                handleFileComplete(reader);
                break;
            case MsgType.FILE_RESULT:
                handleFileResult(reader);
                break;
            case MsgType.USER_LIST:
                // 客户端不主动请求用户列表，收到即忽略
                break;
            default:
                notice("不支持的消息类型: " + MsgType.name(type), 2);
        }
    }

    private void handleBeforeLogin(byte type, Frame frame) {
        if (state == STATE_WAIT_AUTH && System.currentTimeMillis() > authDeadline) {
            sendLoginResult(false, "认证超时，请重新登录");
            close();
            return;
        }
        Codec.Reader reader = Codec.reader(frame.getPayload());
        switch (type) {
            case MsgType.LOGIN_REQ:
                handleLoginRequest(reader);
                break;
            case MsgType.LOGIN_AUTH:
                handleLoginAuth(reader);
                break;
            case MsgType.REGISTER_REQ:
                handleRegister(reader);
                break;
            case MsgType.HEARTBEAT_ACK:
                break;
            default:
                notice("请先登录后再进行操作", 2);
        }
    }

    private void handleLoginRequest(Codec.Reader reader) {
        if (state == STATE_WAIT_AUTH) {
            sendLoginResult(false, "上一次认证尚未完成");
            return;
        }
        String name = reader.str().trim();
        UserStore.UserRecord user = server.users().find(name);
        if (user == null) {
            sendLoginResult(false, "用户不存在，请先注册");
            return;
        }
        if (server.sessions().isOnline(name)) {
            sendLoginResult(false, "该账号已在其他终端登录");
            return;
        }
        pendingName = name;
        pendingVerifier = user.getVerifierHex();
        challenge = Crypto.randomHex(Protocol.CHALLENGE_BYTES);
        authDeadline = System.currentTimeMillis() + 60_000L;
        state = STATE_WAIT_AUTH;
        send(new Frame(MsgType.AUTH_CHALLENGE,
                Codec.writer().str(user.getSaltHex()).str(challenge).bytes()));
    }

    private void handleLoginAuth(Codec.Reader reader) {
        if (state != STATE_WAIT_AUTH) {
            sendLoginResult(false, "登录状态异常，请重试");
            return;
        }
        String response = reader.str();
        String expected = Crypto.authResponse(pendingVerifier, challenge);
        if (!Crypto.safeEquals(expected, response)) {
            authFailures++;
            state = STATE_INIT;
            pendingVerifier = null;
            challenge = null;
            sendLoginResult(false, "口令错误（第 " + authFailures + " 次）");
            if (authFailures >= 3) {
                close();
            }
            return;
        }
        if (!server.sessions().login(pendingName, this)) {
            sendLoginResult(false, "该账号已在其他终端登录");
            state = STATE_INIT;
            return;
        }
        this.username = pendingName;
        this.loginTime = System.currentTimeMillis();
        this.state = STATE_ONLINE;
        this.pendingVerifier = null;
        this.challenge = null;
        sendLoginResult(true, "登录成功");
        Log.info(username + " 登录成功，来源 " + remoteIp);
        server.broadcastUserList();
        deliverOfflineMessages();
        notice("欢迎 " + username + "，当前在线 " + server.sessions().count() + " 人", 0);
    }

    private void deliverOfflineMessages() {
        List<ChatDeliver> messages = server.offline().drain(username);
        for (ChatDeliver message : messages) {
            ChatDeliver offline = new ChatDeliver(ChatDeliver.SCOPE_PRIVATE, message.getFrom(),
                    username, message.getContent(), message.getTime(), true);
            send(new Frame(MsgType.CHAT_DELIVER, offline.toBytes()));
        }
        if (!messages.isEmpty()) {
            notice("已为您补发 " + messages.size() + " 条离线消息", 0);
            Log.info("向 " + username + " 补发离线消息 " + messages.size() + " 条");
        }
    }

    private void handleRegister(Codec.Reader reader) {
        if (state == STATE_ONLINE) {
            notice("已登录状态下不能注册新账号", 2);
            return;
        }
        String name = reader.str().trim();
        String salt = reader.str().trim();
        String verifier = reader.str().trim();
        String error = server.users().register(name, salt, verifier);
        send(new Frame(MsgType.REGISTER_RESP,
                Codec.writer().b(error == null ? 1 : 0)
                        .str(error == null ? "注册成功，请使用新账号登录" : error).bytes()));
        if (error == null) {
            Log.info("新用户注册成功: " + name);
        }
    }

    private void sendLoginResult(boolean success, String message) {
        send(new Frame(MsgType.LOGIN_RESP,
                Codec.writer().b(success ? 1 : 0).str(message)
                        .str(success ? (pendingName == null ? "" : pendingName) : "").bytes()));
    }

    private void handlePrivateChat(Codec.Reader reader) {
        String to = reader.str().trim();
        String content = reader.str().trim();
        if (!allowMessage()) {
            notice("发送过于频繁，请稍后再试", 2);
            return;
        }
        if (content.isEmpty()) {
            return;
        }
        if (content.length() > 2000) {
            notice("单条消息不能超过 2000 个字符", 2);
            return;
        }
        if (to.isEmpty()) {
            notice("接收方不能为空", 2);
            return;
        }
        long now = System.currentTimeMillis();
        if (to.equals(username)) {
            // 给自己发消息：只回显给本人，不进入离线队列
            ChatDeliver selfMessage = new ChatDeliver(ChatDeliver.SCOPE_PRIVATE,
                    username, username, content, now, false);
            send(new Frame(MsgType.CHAT_DELIVER, selfMessage.toBytes()));
            return;
        }
        if (!server.users().exists(to)) {
            notice("用户 " + to + " 不存在", 2);
            return;
        }
        ClientSession target = server.sessions().get(to);
        boolean online = target != null;
        ChatDeliver message = new ChatDeliver(ChatDeliver.SCOPE_PRIVATE, username, to, content, now, !online);
        if (online) {
            target.send(new Frame(MsgType.CHAT_DELIVER, message.toBytes()));
        } else {
            boolean stored = server.offline().append(to, message);
            if (!stored) {
                notice("对方离线且离线消息队列已满，发送失败", 2);
                return;
            }
            notice("对方当前不在线，消息已保存，将在其上线后送达", 1);
        }
        // 回显给发送者，保证界面上出现自己发送的内容
        send(new Frame(MsgType.CHAT_DELIVER, message.toBytes()));
    }

    private void handleGroupChat(Codec.Reader reader) {
        String content = reader.str().trim();
        if (!allowMessage()) {
            notice("发送过于频繁，请稍后再试", 2);
            return;
        }
        if (content.isEmpty()) {
            return;
        }
        if (content.length() > 2000) {
            notice("单条消息不能超过 2000 个字符", 2);
            return;
        }
        ChatDeliver message = ChatDeliver.groupMessage(username, content, System.currentTimeMillis());
        server.sessions().broadcast(new Frame(MsgType.CHAT_DELIVER, message.toBytes()));
    }

    private void handleFileOffer(Codec.Reader reader) {
        String id = reader.str().trim();
        String to = reader.str().trim();
        String fileName = reader.str().trim();
        long size = reader.l();
        String md5 = reader.str().trim();

        if (!TRANSFER_ID.matcher(id).matches()) {
            notice("文件传输标识不合法", 2);
            return;
        }
        if (!MD5.matcher(md5).matches()) {
            notice("文件校验值不合法", 2);
            return;
        }
        if (size < 0 || size > MAX_FILE_SIZE) {
            notice("文件大小超出限制（最大 512 MB）", 2);
            return;
        }
        fileName = sanitizeFileName(fileName);
        if (fileName.isEmpty()) {
            notice("文件名不合法", 2);
            return;
        }
        ClientSession target = server.sessions().get(to);
        if (target == null) {
            notice("对方不在线，暂时无法传输文件", 2);
            return;
        }
        if (!server.files().create(id, username, to, fileName, size, md5)) {
            notice("文件传输请求重复或已失效", 2);
            return;
        }
        FileOffer offer = new FileOffer(id, username, to, fileName, size, md5);
        target.send(new Frame(MsgType.FILE_OFFER_IN, offer.toBytes()));
        Log.info(username + " 向 " + to + " 发起文件传输: " + fileName + " (" + size + " B)");
    }

    private void handleFileAccept(Codec.Reader reader) {
        String id = reader.str();
        boolean accepted = reader.b() == 1;
        FileRelay.Transfer transfer = server.files().get(id);
        if (transfer == null || !transfer.getTo().equals(username)) {
            notice("文件传输请求不存在或已过期", 2);
            return;
        }
        transfer.setAccepted(accepted);
        server.sessions().sendTo(transfer.getFrom(), new Frame(MsgType.FILE_ACCEPT_RESP,
                Codec.writer().str(id).b(accepted ? 1 : 0).bytes()));
        if (!accepted) {
            server.files().remove(id);
            Log.info(username + " 拒绝接收文件 " + transfer.getFileName());
        }
    }

    private void handleFileChunk(Codec.Reader reader) {
        String id = reader.str();
        int seq = reader.i();
        int length = reader.i();
        if (length < 0 || length > 64 * 1024) {
            notice("文件分块长度非法", 2);
            return;
        }
        byte[] data = reader.raw(length);
        FileRelay.Transfer transfer = server.files().get(id);
        if (transfer == null || !transfer.getFrom().equals(username) || !transfer.isAccepted() || seq < 0) {
            return;
        }
        transfer.touch();
        server.sessions().sendTo(transfer.getTo(), new Frame(MsgType.FILE_CHUNK,
                Codec.writer().str(id).i(seq).i(length).raw(data).bytes()));
    }

    private void handleFileComplete(Codec.Reader reader) {
        String id = reader.str();
        String md5 = reader.str();
        FileRelay.Transfer transfer = server.files().get(id);
        if (transfer == null || !transfer.getFrom().equals(username)) {
            return;
        }
        transfer.touch();
        server.sessions().sendTo(transfer.getTo(), new Frame(MsgType.FILE_COMPLETE,
                Codec.writer().str(id).str(md5).bytes()));
    }

    private void handleFileResult(Codec.Reader reader) {
        String id = reader.str();
        boolean ok = reader.b() == 1;
        String message = reader.str();
        FileRelay.Transfer transfer = server.files().get(id);
        if (transfer == null || !transfer.getTo().equals(username)) {
            return;
        }
        server.sessions().sendTo(transfer.getFrom(), new Frame(MsgType.FILE_RESULT,
                Codec.writer().str(id).b(ok ? 1 : 0).str(message).bytes()));
        server.files().remove(id);
        Log.info("文件传输结束 " + transfer.getFileName() + (ok ? " 成功" : " 失败: " + message));
    }

    private boolean allowMessage() {
        long now = System.currentTimeMillis();
        if (now - rateWindowStart > 10_000L) {
            rateWindowStart = now;
            rateCount = 0;
        }
        return ++rateCount <= 30;
    }

    private String sanitizeFileName(String name) {
        if (name == null) {
            return "";
        }
        String value = name.replace('\\', '/');
        int index = value.lastIndexOf('/');
        if (index >= 0) {
            value = value.substring(index + 1);
        }
        value = value.replaceAll("[\\p{Cntrl}]", "").trim();
        return value.length() > 120 ? value.substring(0, 120) : value;
    }

    public void send(Frame frame) {
        if (closed.get()) {
            return;
        }
        try {
            synchronized (sendLock) {
                frame.write(out);
            }
        } catch (IOException e) {
            close();
        }
    }

    private void notice(String text, int level) {
        send(new Frame(MsgType.NOTICE, Codec.writer().str(text).b(level).bytes()));
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // 忽略关闭异常
        }
        String name = username;
        if (state == STATE_ONLINE && name != null) {
            server.sessions().logout(name, this);
            server.files().removeByUser(name);
            Log.info(name + " 下线，当前在线 " + server.sessions().count() + " 人");
            server.broadcastUserList();
        }
    }

    public String getUsername() {
        return username;
    }

    public String getRemoteIp() {
        return remoteIp;
    }

    public long getLoginTime() {
        return loginTime;
    }

    public boolean isOnline() {
        return state == STATE_ONLINE;
    }
}
