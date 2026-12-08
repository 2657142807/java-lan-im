package com.cumt.lanim.common;

/**
 * 系统级常量。集中定义协议魔数、版本号、端口与分块大小，便于客户端与服务端保持一致。
 */
public final class Protocol {

    /** 帧头魔数，ASCII 为 "LANI"，用于快速识别非法连接。 */
    public static final int MAGIC = 0x4C414E49;

    /** 协议版本号，升级不兼容协议时递增。 */
    public static final byte VERSION = 1;

    /** 服务端默认监听端口。 */
    public static final int DEFAULT_PORT = 8888;

    /** 单帧最大长度（1 MB），防止恶意长度字段导致内存耗尽。 */
    public static final int MAX_FRAME_SIZE = 1024 * 1024;

    /** 文件传输分块大小（8 KB）。 */
    public static final int FILE_CHUNK_SIZE = 8 * 1024;

    /** 每个用户最多缓存的离线消息条数。 */
    public static final int MAX_OFFLINE_MESSAGES = 100;

    /** 登录挑战随机数的字节长度。 */
    public static final int CHALLENGE_BYTES = 16;

    /** 口令盐值字节长度。 */
    public static final int SALT_BYTES = 16;

    private Protocol() {
    }
}
