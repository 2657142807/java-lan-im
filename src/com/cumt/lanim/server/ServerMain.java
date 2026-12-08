package com.cumt.lanim.server;

import com.cumt.lanim.util.Log;
import com.cumt.lanim.util.UiTheme;

import javax.swing.SwingUtilities;
import java.util.Arrays;

/** 服务端启动入口。 */
public class ServerMain {

    public static void main(String[] args) throws Exception {
        boolean noGui = Arrays.asList(args).contains("--nogui");
        ServerConfig config = ServerConfig.load();
        Log.initFile(config.getDataDir());
        Log.info("========================================");
        Log.info("  LAN-IM 局域网即时通信系统 服务端");
        Log.info("  指派 IP 范围: " + config.getIpRange());
        Log.info("  系统使用 IP: " + config.getBindIp() + "  端口: " + config.getPort());
        Log.info("========================================");

        ImServer server = new ImServer(config);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));

        if (noGui) {
            Log.info("服务端以无界面模式运行，按 Ctrl+C 停止");
            Thread.currentThread().join();
            return;
        }
        UiTheme.install();
        SwingUtilities.invokeLater(() -> new ServerFrame(server).setVisible(true));
    }
}
