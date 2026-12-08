package com.cumt.lanim.client;

import com.cumt.lanim.common.FileResult;
import com.cumt.lanim.common.Protocol;
import com.cumt.lanim.util.Crypto;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** 文件发送任务，负责校验、协商分块与进度回调。需在后台线程运行。 */
public class FileSender implements Runnable {

    /** 发送状态回调。 */
    public interface Callback {
        void onState(String text);

        void onProgress(long sent, long total, double speedKb);

        void onFinished(boolean success, String message);
    }

    private final ImClient client;
    private final String to;
    private final File file;
    private final Callback callback;

    public FileSender(ImClient client, String to, File file, Callback callback) {
        this.client = client;
        this.to = to;
        this.file = file;
        this.callback = callback;
    }

    @Override
    public void run() {
        try {
            callback.onState("正在计算文件校验值…");
            String md5 = Crypto.md5Hex(file);
            String id = java.util.UUID.randomUUID().toString();
            CompletableFuture<Boolean> acceptFuture = client.prepareAccept(id);
            client.offerFile(id, to, file.getName(), file.length(), md5);
            callback.onState("等待对方确认…");
            boolean accepted;
            try {
                accepted = acceptFuture.get(60, TimeUnit.SECONDS);
            } catch (Exception e) {
                callback.onFinished(false, "对方在规定时间内未确认");
                return;
            }
            if (!accepted) {
                callback.onFinished(false, "对方拒绝接收文件");
                return;
            }
            CompletableFuture<FileResult> resultFuture = client.prepareResult(id);
            sendChunks(id, md5);
            callback.onState("等待接收方校验…");
            FileResult result = resultFuture.get(60, TimeUnit.SECONDS);
            callback.onFinished(result.isSuccess(), result.getMessage());
        } catch (Exception e) {
            callback.onFinished(false, "传输失败：" + e.getMessage());
        }
    }

    private void sendChunks(String id, String md5) throws Exception {
        byte[] buffer = new byte[Protocol.FILE_CHUNK_SIZE];
        long total = file.length();
        long sent = 0;
        int seq = 0;
        long start = System.currentTimeMillis();
        long lastReport = 0;
        try (InputStream in = new FileInputStream(file)) {
            int n;
            while ((n = in.read(buffer)) != -1) {
                client.sendFileChunk(id, seq++, buffer, n);
                sent += n;
                long now = System.currentTimeMillis();
                if (now - lastReport >= 60 || sent == total) {
                    lastReport = now;
                    double seconds = Math.max((now - start) / 1000.0, 0.001);
                    callback.onProgress(sent, total, sent / 1024.0 / seconds);
                }
                if (sent == total) {
                    break;
                }
            }
        }
        client.sendFileComplete(id, md5);
    }
}
