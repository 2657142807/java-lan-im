package com.cumt.lanim.server;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** 服务端配置，默认值与 config/server.properties、系统属性依次覆盖。 */
public class ServerConfig {

    private String bindIp = "172.18.193.88";
    private String ipRange = "172.18.193~172.18.212";
    private int port = 8888;
    private String dataDir = "data";

    public static ServerConfig load() {
        ServerConfig config = new ServerConfig();
        Properties props = new Properties();
        Path file = Paths.get("config", "server.properties");
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file);
                 InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (IOException e) {
                System.err.println("读取服务端配置失败: " + e.getMessage());
            }
        }
        config.bindIp = props.getProperty("server.ip", config.bindIp).trim();
        config.ipRange = props.getProperty("server.ipRange", config.ipRange).trim();
        config.port = parseInt(props.getProperty("server.port"), config.port);
        config.dataDir = props.getProperty("server.dataDir", config.dataDir).trim();

        config.bindIp = System.getProperty("server.ip", config.bindIp).trim();
        config.ipRange = System.getProperty("server.ipRange", config.ipRange).trim();
        config.port = parseInt(System.getProperty("server.port"), config.port);
        config.dataDir = System.getProperty("server.dataDir", config.dataDir).trim();
        return config;
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public String getBindIp() {
        return bindIp;
    }

    public String getIpRange() {
        return ipRange;
    }

    public int getPort() {
        return port;
    }

    public String getDataDir() {
        return dataDir;
    }
}
