package com.cumt.lanim.common;

import java.text.SimpleDateFormat;
import java.util.Date;

/** 在线用户信息，用于服务端下发用户列表。 */
public class UserInfo {

    private final String username;
    private final String ip;
    private final long loginTime;

    public UserInfo(String username, String ip, long loginTime) {
        this.username = username;
        this.ip = ip;
        this.loginTime = loginTime;
    }

    public String getUsername() {
        return username;
    }

    public String getIp() {
        return ip;
    }

    public long getLoginTime() {
        return loginTime;
    }

    public String getLoginTimeText() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date(loginTime));
    }

    public byte[] toBytes() {
        return Codec.writer().str(username).str(ip).l(loginTime).bytes();
    }

    public static UserInfo from(Codec.Reader reader) {
        return new UserInfo(reader.str(), reader.str(), reader.l());
    }

    @Override
    public String toString() {
        return username;
    }
}
