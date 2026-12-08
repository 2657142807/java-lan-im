package com.cumt.lanim.common;

import java.text.SimpleDateFormat;
import java.util.Date;

/** 服务端投递给客户端的聊天消息，私聊与群聊共用。 */
public class ChatDeliver {

    public static final byte SCOPE_PRIVATE = 0;
    public static final byte SCOPE_GROUP = 1;

    private final byte scope;
    private final String from;
    private final String to;
    private final String content;
    private final long time;
    private final boolean offline;

    public ChatDeliver(byte scope, String from, String to, String content, long time, boolean offline) {
        this.scope = scope;
        this.from = from;
        this.to = to == null ? "" : to;
        this.content = content;
        this.time = time;
        this.offline = offline;
    }

    public static ChatDeliver privateMessage(String from, String to, String content, long time) {
        return new ChatDeliver(SCOPE_PRIVATE, from, to, content, time, false);
    }

    public static ChatDeliver groupMessage(String from, String content, long time) {
        return new ChatDeliver(SCOPE_GROUP, from, "", content, time, false);
    }

    public byte getScope() {
        return scope;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public String getContent() {
        return content;
    }

    public long getTime() {
        return time;
    }

    public boolean isOffline() {
        return offline;
    }

    public boolean isGroup() {
        return scope == SCOPE_GROUP;
    }

    public String getTimeText() {
        return new SimpleDateFormat("HH:mm").format(new Date(time));
    }

    public byte[] toBytes() {
        return Codec.writer().b(scope).str(from).str(to).str(content).l(time).b(offline ? 1 : 0).bytes();
    }

    public static ChatDeliver from(Codec.Reader reader) {
        byte scope = reader.b();
        String from = reader.str();
        String to = reader.str();
        String content = reader.str();
        long time = reader.l();
        boolean offline = reader.b() == 1;
        return new ChatDeliver(scope, from, to, content, time, offline);
    }
}
