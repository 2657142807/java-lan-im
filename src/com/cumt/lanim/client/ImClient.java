package com.cumt.lanim.client;

import com.cumt.lanim.common.ChatDeliver;
import com.cumt.lanim.common.Codec;
import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.common.FileResult;
import com.cumt.lanim.common.Frame;
import com.cumt.lanim.common.LoginResult;
import com.cumt.lanim.common.MsgType;
import com.cumt.lanim.common.UserInfo;
import com.cumt.lanim.util.Crypto;

import javax.swing.SwingUtilities;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * 客户端网络层。负责连接管理、认证握手、消息编解码与事件分发。
 * 所有界面回调统一切换到 Swing 事件线程执行。
 */
public class ImClient {

    /** 界面事件监听器。 */
    public interface Listener {
        default void onUserList(List<UserInfo> users) {
        }

        default void onChat(ChatDeliver message) {
        }

        default void onFileOffer(FileOffer offer) {
        }

        default void onFileAccept(String id, boolean accepted) {
        }

        default void onFileChunk(String id, int seq, byte[] data) {
        }

        default void onFileComplete(String id) {
        }

        default void onFileResult(String id, FileResult result) {
        }

        default void onNotice(String text, int level) {
        }

        default void onDisconnected(String reason) {
        }
    }

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private Thread readerThread;
    private ScheduledExecutorService heartbeat;
    private ExecutorService fileExecutor;
    private volatile boolean running;
    private volatile Listener listener;
    private final List<Consumer<Listener>> pending = new ArrayList<>();
    private final Object writeLock = new Object();
    private String username;
    private String host;
    private int port;

    private String pendingPassword;
    private CompletableFuture<LoginResult> loginFuture;
    private CompletableFuture<String> registerFuture;
    private final Map<String, CompletableFuture<Boolean>> acceptWaiters = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<FileResult>> resultWaiters = new ConcurrentHashMap<>();

    /** 建立 TCP 连接并启动接收线程。 */
    public void connect(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        socket.setTcpNoDelay(true);
        socket.setKeepAlive(true);
        in = new DataInputStream(socket.getInputStream());
        out = new DataOutputStream(socket.getOutputStream());
        running = true;
        readerThread = new Thread(this::readLoop, "im-client-reader");
        readerThread.setDaemon(true);
        readerThread.start();
        heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "im-client-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        heartbeat.scheduleAtFixedRate(this::sendHeartbeat, 20, 20, TimeUnit.SECONDS);
        // 文件分块在独立线程处理，避免大量数据块阻塞 Swing 事件线程
        fileExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "im-client-file");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** 登录，阻塞等待服务端认证结果。 */
    public LoginResult login(String name, String password) throws Exception {
        if (!running) {
            return new LoginResult(false, "尚未连接服务器", "");
        }
        this.pendingPassword = password;
        this.loginFuture = new CompletableFuture<>();
        send(new Frame(MsgType.LOGIN_REQ, Codec.writer().str(name).bytes()));
        LoginResult result = loginFuture.get(12, TimeUnit.SECONDS);
        if (result.isSuccess()) {
            this.username = result.getUsername();
        }
        return result;
    }

    /** 注册，返回 null 表示成功，否则返回错误提示。 */
    public String register(String name, String password) throws Exception {
        if (!running) {
            return "尚未连接服务器";
        }
        String salt = Crypto.randomHex(16);
        String verifier = Crypto.passwordVerifier(salt, password);
        this.registerFuture = new CompletableFuture<>();
        send(new Frame(MsgType.REGISTER_REQ,
                Codec.writer().str(name).str(salt).str(verifier).bytes()));
        return registerFuture.get(10, TimeUnit.SECONDS);
    }

    private void readLoop() {
        try {
            while (running) {
                Frame frame = Frame.read(in);
                if (frame == null) {
                    if (running) {
                        notifyDisconnected("与服务器的连接已断开");
                    }
                    break;
                }
                handle(frame);
            }
        } catch (IOException e) {
            if (running) {
                notifyDisconnected("与服务器的连接已断开：" + e.getMessage());
            }
        } catch (RuntimeException e) {
            if (running) {
                notifyDisconnected("处理服务器消息失败：" + e.getMessage());
            }
        } finally {
            running = false;
            if (heartbeat != null) {
                heartbeat.shutdownNow();
            }
        }
    }

    private void handle(Frame frame) {
        Codec.Reader reader = Codec.reader(frame.getPayload());
        switch (frame.getType()) {
            case MsgType.AUTH_CHALLENGE: {
                String salt = reader.str();
                String challenge = reader.str();
                String verifier = Crypto.passwordVerifier(salt, pendingPassword == null ? "" : pendingPassword);
                send(new Frame(MsgType.LOGIN_AUTH,
                        Codec.writer().str(Crypto.authResponse(verifier, challenge)).bytes()));
                break;
            }
            case MsgType.LOGIN_RESP: {
                boolean success = reader.b() == 1;
                String message = reader.str();
                String name = reader.str();
                CompletableFuture<LoginResult> future = loginFuture;
                if (future != null) {
                    future.complete(new LoginResult(success, message, name));
                }
                break;
            }
            case MsgType.REGISTER_RESP: {
                boolean success = reader.b() == 1;
                String message = reader.str();
                CompletableFuture<String> future = registerFuture;
                if (future != null) {
                    future.complete(success ? null : message);
                }
                break;
            }
            case MsgType.USER_LIST: {
                int count = reader.i();
                List<UserInfo> users = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    users.add(UserInfo.from(reader));
                }
                dispatch(l -> l.onUserList(users));
                break;
            }
            case MsgType.CHAT_DELIVER:
                ChatDeliver message = ChatDeliver.from(reader);
                dispatch(l -> l.onChat(message));
                break;
            case MsgType.FILE_OFFER_IN: {
                FileOffer offer = FileOffer.from(reader);
                dispatch(l -> l.onFileOffer(offer));
                break;
            }
            case MsgType.FILE_ACCEPT_RESP: {
                String id = reader.str();
                boolean accepted = reader.b() == 1;
                CompletableFuture<Boolean> waiter = acceptWaiters.remove(id);
                if (waiter != null) {
                    waiter.complete(accepted);
                }
                dispatch(l -> l.onFileAccept(id, accepted));
                break;
            }
            case MsgType.FILE_CHUNK: {
                String id = reader.str();
                int seq = reader.i();
                int length = reader.i();
                byte[] data = reader.raw(length);
                fileExecutor.execute(() -> {
                    Listener current = listener;
                    if (current != null) {
                        current.onFileChunk(id, seq, data);
                    }
                });
                break;
            }
            case MsgType.FILE_COMPLETE: {
                String id = reader.str();
                fileExecutor.execute(() -> {
                    Listener current = listener;
                    if (current != null) {
                        current.onFileComplete(id);
                    }
                });
                break;
            }
            case MsgType.FILE_RESULT: {
                String id = reader.str();
                boolean ok = reader.b() == 1;
                String resultMessage = reader.str();
                CompletableFuture<FileResult> waiter = resultWaiters.remove(id);
                if (waiter != null) {
                    waiter.complete(new FileResult(ok, resultMessage));
                }
                dispatch(l -> l.onFileResult(id, new FileResult(ok, resultMessage)));
                break;
            }
            case MsgType.NOTICE: {
                String text = reader.str();
                int level = reader.b();
                dispatch(l -> l.onNotice(text, level));
                break;
            }
            case MsgType.HEARTBEAT_ACK:
                break;
            default:
                break;
        }
    }

    /** 设置界面监听器，并补发监听器就绪前缓存的事件。 */
    public void setListener(Listener listener) {
        SwingUtilities.invokeLater(() -> {
            this.listener = listener;
            for (Consumer<Listener> action : new ArrayList<>(pending)) {
                action.accept(listener);
            }
            pending.clear();
        });
    }

    private void dispatch(Consumer<Listener> action) {
        SwingUtilities.invokeLater(() -> {
            Listener current = listener;
            if (current == null) {
                if (pending.size() < 200) {
                    pending.add(action);
                }
            } else {
                action.accept(current);
            }
        });
    }

    private void notifyDisconnected(String reason) {
        running = false;
        dispatch(l -> l.onDisconnected(reason));
        if (loginFuture != null) {
            loginFuture.complete(new LoginResult(false, reason, ""));
        }
        for (CompletableFuture<Boolean> future : acceptWaiters.values()) {
            future.complete(false);
        }
        acceptWaiters.clear();
    }

    private void sendHeartbeat() {
        try {
            send(new Frame(MsgType.HEARTBEAT, new byte[0]));
        } catch (RuntimeException e) {
            close();
        }
    }

    public void sendPrivate(String to, String content) {
        send(new Frame(MsgType.CHAT_PRIVATE_REQ, Codec.writer().str(to).str(content).bytes()));
    }

    public void sendGroup(String content) {
        send(new Frame(MsgType.CHAT_GROUP_REQ, Codec.writer().str(content).bytes()));
    }

    /** 发起文件传输。传输标识由调用方生成，便于提前注册异步等待器。 */
    public void offerFile(String id, String to, String fileName, long size, String md5) {
        send(new Frame(MsgType.FILE_OFFER,
                Codec.writer().str(id).str(to).str(fileName).l(size).str(md5).bytes()));
    }

    public CompletableFuture<Boolean> prepareAccept(String id) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        acceptWaiters.put(id, future);
        return future;
    }

    public CompletableFuture<FileResult> prepareResult(String id) {
        CompletableFuture<FileResult> future = new CompletableFuture<>();
        resultWaiters.put(id, future);
        return future;
    }

    public void sendFileChunk(String id, int seq, byte[] data, int length) {
        send(new Frame(MsgType.FILE_CHUNK,
                Codec.writer().str(id).i(seq).i(length).raw(java.util.Arrays.copyOf(data, length)).bytes()));
    }

    public void sendFileComplete(String id, String md5) {
        send(new Frame(MsgType.FILE_COMPLETE, Codec.writer().str(id).str(md5).bytes()));
    }

    public void acceptFile(String id, boolean accepted) {
        send(new Frame(MsgType.FILE_ACCEPT, Codec.writer().str(id).b(accepted ? 1 : 0).bytes()));
    }

    public void sendFileResult(String id, boolean ok, String message) {
        send(new Frame(MsgType.FILE_RESULT, Codec.writer().str(id).b(ok ? 1 : 0).str(message).bytes()));
    }

    private void send(Frame frame) {
        if (!running || out == null) {
            throw new IllegalStateException("连接尚未建立");
        }
        try {
            synchronized (writeLock) {
                frame.write(out);
            }
        } catch (IOException e) {
            close();
            throw new IllegalStateException("发送失败：" + e.getMessage(), e);
        }
    }

    public void close() {
        running = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            // 忽略
        }
        if (heartbeat != null) {
            heartbeat.shutdownNow();
        }
        if (fileExecutor != null) {
            fileExecutor.shutdownNow();
        }
    }

    public boolean isConnected() {
        return running;
    }

    public String getUsername() {
        return username;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }
}
