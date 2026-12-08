package com.cumt.lanim.common;

/** 文件传输请求描述。 */
public class FileOffer {

    private final String transferId;
    private final String from;
    private final String to;
    private final String fileName;
    private final long size;
    private final String md5;

    public FileOffer(String transferId, String from, String to, String fileName, long size, String md5) {
        this.transferId = transferId;
        this.from = from;
        this.to = to;
        this.fileName = fileName;
        this.size = size;
        this.md5 = md5;
    }

    public String getTransferId() {
        return transferId;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public String getFileName() {
        return fileName;
    }

    public long getSize() {
        return size;
    }

    public String getMd5() {
        return md5;
    }

    public String getSizeText() {
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        return String.format("%.1f MB", size / 1024.0 / 1024.0);
    }

    public byte[] toBytes() {
        return Codec.writer().str(transferId).str(from).str(to).str(fileName).l(size).str(md5).bytes();
    }

    public static FileOffer from(Codec.Reader reader) {
        return new FileOffer(reader.str(), reader.str(), reader.str(), reader.str(), reader.l(), reader.str());
    }
}
