package com.cumt.lanim.common;

/**
 * 消息类型常量。每一种类型对应一种请求或应答报文，收发双方按类型解析负载。
 */
public final class MsgType {

    public static final byte LOGIN_REQ = 1;
    public static final byte AUTH_CHALLENGE = 2;
    public static final byte LOGIN_AUTH = 3;
    public static final byte LOGIN_RESP = 4;

    public static final byte REGISTER_REQ = 5;
    public static final byte REGISTER_RESP = 6;

    public static final byte USER_LIST = 7;

    public static final byte CHAT_PRIVATE_REQ = 8;
    public static final byte CHAT_GROUP_REQ = 9;
    public static final byte CHAT_DELIVER = 10;

    public static final byte FILE_OFFER = 11;
    public static final byte FILE_OFFER_IN = 12;
    public static final byte FILE_ACCEPT = 13;
    public static final byte FILE_ACCEPT_RESP = 14;
    public static final byte FILE_CHUNK = 15;
    public static final byte FILE_COMPLETE = 16;
    public static final byte FILE_RESULT = 17;

    public static final byte HEARTBEAT = 18;
    public static final byte HEARTBEAT_ACK = 19;
    public static final byte LOGOUT = 20;
    public static final byte NOTICE = 21;

    private MsgType() {
    }

    /** 返回消息类型的中文名称，用于日志与异常提示。 */
    public static String name(byte type) {
        switch (type) {
            case LOGIN_REQ: return "LOGIN_REQ";
            case AUTH_CHALLENGE: return "AUTH_CHALLENGE";
            case LOGIN_AUTH: return "LOGIN_AUTH";
            case LOGIN_RESP: return "LOGIN_RESP";
            case REGISTER_REQ: return "REGISTER_REQ";
            case REGISTER_RESP: return "REGISTER_RESP";
            case USER_LIST: return "USER_LIST";
            case CHAT_PRIVATE_REQ: return "CHAT_PRIVATE_REQ";
            case CHAT_GROUP_REQ: return "CHAT_GROUP_REQ";
            case CHAT_DELIVER: return "CHAT_DELIVER";
            case FILE_OFFER: return "FILE_OFFER";
            case FILE_OFFER_IN: return "FILE_OFFER_IN";
            case FILE_ACCEPT: return "FILE_ACCEPT";
            case FILE_ACCEPT_RESP: return "FILE_ACCEPT_RESP";
            case FILE_CHUNK: return "FILE_CHUNK";
            case FILE_COMPLETE: return "FILE_COMPLETE";
            case FILE_RESULT: return "FILE_RESULT";
            case HEARTBEAT: return "HEARTBEAT";
            case HEARTBEAT_ACK: return "HEARTBEAT_ACK";
            case LOGOUT: return "LOGOUT";
            case NOTICE: return "NOTICE";
            default: return "UNKNOWN(" + type + ")";
        }
    }
}
