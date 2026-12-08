package com.cumt.lanim.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 轻量日志组件。日志同时输出到控制台、界面日志区与 logs/server.log 文件。
 */
public final class Log {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final List<Consumer<String>> LISTENERS = new CopyOnWriteArrayList<>();
    private static BufferedWriter fileWriter;

    private Log() {
    }

    public static synchronized void initFile(String dataDir) {
        if (fileWriter != null) {
            return;
        }
        try {
            Path dir = Paths.get(dataDir, "logs");
            Files.createDirectories(dir);
            fileWriter = Files.newBufferedWriter(dir.resolve("server.log"), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("日志文件初始化失败: " + e.getMessage());
        }
    }

    public static void addListener(Consumer<String> listener) {
        LISTENERS.add(listener);
    }

    public static void info(String message) {
        write("INFO ", message);
    }

    public static void warn(String message) {
        write("WARN ", message);
    }

    public static void error(String message) {
        write("ERROR", message);
    }

    private static synchronized void write(String level, String message) {
        String line = "[" + LocalDateTime.now().format(TIME) + "] [" + level + "] " + message;
        System.out.println(line);
        for (Consumer<String> listener : LISTENERS) {
            try {
                listener.accept(line);
            } catch (RuntimeException ignored) {
                // 界面日志监听器异常不能影响服务端主流程
            }
        }
        if (fileWriter != null) {
            try {
                fileWriter.write(line);
                fileWriter.newLine();
                fileWriter.flush();
            } catch (IOException ignored) {
                // 写日志失败不阻断业务
            }
        }
    }
}
