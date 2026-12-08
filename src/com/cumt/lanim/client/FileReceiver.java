package com.cumt.lanim.client;

import com.cumt.lanim.common.FileOffer;
import com.cumt.lanim.util.Crypto;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** 文件接收器：写入临时文件，完成后校验 MD5 并移动到接收目录。 */
public class FileReceiver {

    private final FileOffer offer;
    private final Path targetDir;
    private final File tempFile;
    private final MessageDigest digest;
    private OutputStream out;
    private long received;

    public FileReceiver(FileOffer offer, String downloadDir) throws Exception {
        this.offer = offer;
        this.targetDir = Paths.get(downloadDir);
        Files.createDirectories(targetDir);
        this.tempFile = Files.createTempFile(targetDir, "recv-", ".part").toFile();
        this.out = new BufferedOutputStream(new FileOutputStream(tempFile));
        this.digest = MessageDigest.getInstance("MD5");
    }

    public String getId() {
        return offer.getTransferId();
    }

    public synchronized void append(byte[] data) throws IOException {
        out.write(data);
        digest.update(data);
        received += data.length;
    }

    public long getReceived() {
        return received;
    }

    public long getTotal() {
        return offer.getSize();
    }

    /** 完成接收，校验通过后返回最终文件，否则抛出异常。 */
    public synchronized File finish() throws IOException {
        out.close();
        out = null;
        String actual = Crypto.toHex(digest.digest());
        if (!actual.equalsIgnoreCase(offer.getMd5())) {
            Files.deleteIfExists(tempFile.toPath());
            throw new IOException("文件校验失败，可能传输不完整");
        }
        String name = offer.getFileName().replaceAll("[\\\\/:*?\"<>|]", "_");
        Path target = unique(targetDir.resolve(name));
        Files.move(tempFile.toPath(), target);
        return target.toFile();
    }

    public void abort() {
        try {
            if (out != null) {
                out.close();
            }
        } catch (IOException ignored) {
            // 忽略
        }
        try {
            Files.deleteIfExists(tempFile.toPath());
        } catch (IOException ignored) {
            // 忽略
        }
    }

    private Path unique(Path path) {
        if (!Files.exists(path)) {
            return path;
        }
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; i < 1000; i++) {
            Path candidate = path.resolveSibling(base + "(" + i + ")" + ext);
            if (!Files.exists(candidate)) {
                return candidate;
            }
        }
        return path;
    }
}
