package com.cumt.lanim.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** 客户端配置，支持 config/client.properties 与 -Dserver.ip / -Dserver.port 覆盖。 */
public class ClientConfig {

    private String serverIp = "172.18.193.88";
    private int port = 8888;

    public static ClientConfig load() {
        ClientConfig config = new ClientConfig();
        Properties props = new Properties();
        Path file = Paths.get("config", "client.properties");
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file);
                 InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            } catch (IOException e) {
                System.err.println("读取客户端配置失败: " + e.getMessage());
            }
        }
        config.serverIp = props.getProperty("server.ip", config.serverIp).trim();
        config.port = parseInt(props.getProperty("server.port"), config.port);
        config.serverIp = System.getProperty("server.ip", config.serverIp).trim();
        config.port = parseInt(System.getProperty("server.port"), config.port);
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

    public String getServerIp() {
        return serverIp;
    }

    public void setServerIp(String serverIp) {
        this.serverIp = serverIp;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }
}
