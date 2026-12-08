package com.cumt.lanim.server;

import com.cumt.lanim.common.Codec;
import com.cumt.lanim.common.Frame;
import com.cumt.lanim.common.MsgType;
import com.cumt.lanim.common.UserInfo;
import com.cumt.lanim.util.Log;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 即时通信服务端。负责端口监听、连接接入、会话管理与用户列表广播。
 */
public class ImServer {

    private final ServerConfig config;
    private final UserStore userStore;
    private final OfflineStore offlineStore;
    private final SessionManager sessions = new SessionManager();
    private final FileRelay fileRelay = new FileRelay();

    private ServerSocket serverSocket;
    private ExecutorService workerPool;
    private Thread acceptThread;
    private Thread housekeepingThread;
    private volatile boolean running;
    private boolean boundToAssignedIp;

    public ImServer(ServerConfig config) throws IOException {
        this.config = config;
        this.userStore = new UserStore(config.getDataDir());
        this.offlineStore = new OfflineStore(config.getDataDir());
    }

    /** 启动服务端。若本机未配置指派 IP，则回退为监听全部网卡，保证单机调试可用。 */
    public synchronized void start() throws IOException {
        if (running) {
            return;
        }
        InetAddress assigned = InetAddress.getByName(config.getBindIp());
        boundToAssignedIp = isLocalAddress(assigned);
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(boundToAssignedIp ? assigned : null, config.getPort()), 64);

        AtomicInteger index = new AtomicInteger();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "session-" + index.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        workerPool = Executors.newCachedThreadPool(factory);

        running = true;
        acceptThread = new Thread(this::acceptLoop, "accept-loop");
        acceptThread.setDaemon(true);
        acceptThread.start();

        housekeepingThread = new Thread(this::housekeepingLoop, "housekeeping");
        housekeepingThread.setDaemon(true);
        housekeepingThread.start();

        Log.info("服务端启动成功，监听端口 " + config.getPort());
        Log.info("指派 IP 范围 " + config.getIpRange() + "，系统使用 " + config.getBindIp());
        Log.info("指派地址 " + config.getBindIp() + ":" + config.getPort()
                + (boundToAssignedIp ? "（已绑定）" : "（本机未配置该地址，已监听全部网卡）"));
        Log.info("用户数据目录 " + config.getDataDir() + "，已注册用户 " + userStore.size() + " 个");
    }

    private boolean isLocalAddress(InetAddress address) {
        try {
            return NetworkInterface.getByInetAddress(address) != null;
        } catch (SocketException e) {
            return false;
        }
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true);
                socket.setKeepAlive(true);
                ClientSession session = new ClientSession(this, socket);
                Log.info("客户端接入 " + socket.getInetAddress().getHostAddress() + ":" + socket.getPort());
                workerPool.execute(session);
            } catch (IOException e) {
                if (running) {
                    Log.warn("接受连接失败: " + e.getMessage());
                }
            }
        }
    }

    private void housekeepingLoop() {
        while (running) {
            try {
                Thread.sleep(60_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            fileRelay.cleanup(10 * 60_000L);
        }
    }

    /** 向所有在线用户广播最新的用户列表。 */
    public void broadcastUserList() {
        List<UserInfo> users = sessions.snapshot();
        Codec.Writer writer = Codec.writer().i(users.size());
        for (UserInfo user : users) {
            writer.raw(user.toBytes());
        }
        sessions.broadcast(new Frame(MsgType.USER_LIST, writer.bytes()));
    }

    /** 向指定用户发送系统通知。 */
    public void notify(String username, String text, int level) {
        sessions.sendTo(username, new Frame(MsgType.NOTICE,
                Codec.writer().str(text).b(level).bytes()));
    }

    /** 管理员向所有在线用户广播公告。 */
    public void broadcastNotice(String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        String content = "【系统公告】" + text.trim();
        sessions.broadcast(new Frame(MsgType.NOTICE,
                Codec.writer().str(content).b(0).bytes()));
        Log.info("管理员广播公告: " + text.trim());
    }

    /** 管理员强制指定用户下线。 */
    public boolean kick(String username, String reason) {
        ClientSession session = sessions.get(username);
        if (session == null) {
            return false;
        }
        session.send(new Frame(MsgType.NOTICE,
                Codec.writer().str(reason).b(2).bytes()));
        session.close();
        Log.warn("管理员将 " + username + " 强制下线");
        return true;
    }

    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // 关闭监听套接字时的异常无需处理
        }
        sessions.closeAll();
        if (workerPool != null) {
            workerPool.shutdownNow();
        }
        Log.info("服务端已停止");
    }

    public boolean isRunning() {
        return running;
    }

    public ServerConfig getConfig() {
        return config;
    }

    public UserStore users() {
        return userStore;
    }

    public OfflineStore offline() {
        return offlineStore;
    }

    public SessionManager sessions() {
        return sessions;
    }

    public FileRelay files() {
        return fileRelay;
    }

    public boolean isBoundToAssignedIp() {
        return boundToAssignedIp;
    }

    public String getListenText() {
        return (boundToAssignedIp ? config.getBindIp() : "0.0.0.0") + ":" + config.getPort();
    }
}
