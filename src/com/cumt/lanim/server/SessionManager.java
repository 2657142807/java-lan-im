package com.cumt.lanim.server;

import com.cumt.lanim.common.Frame;
import com.cumt.lanim.common.UserInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 在线会话管理器，负责用户上线、下线、列表快照与消息投递。 */
public class SessionManager {

    private final Map<String, ClientSession> online = new ConcurrentHashMap<>();

    /** 用户上线，返回 false 表示该账号已在线。 */
    public boolean login(String username, ClientSession session) {
        return online.putIfAbsent(username, session) == null;
    }

    public void logout(String username, ClientSession session) {
        if (username != null) {
            online.remove(username, session);
        }
    }

    public boolean isOnline(String username) {
        return username != null && online.containsKey(username);
    }

    public ClientSession get(String username) {
        return username == null ? null : online.get(username);
    }

    public Collection<ClientSession> all() {
        return online.values();
    }

    public int count() {
        return online.size();
    }

    public List<UserInfo> snapshot() {
        List<UserInfo> list = new ArrayList<>();
        for (ClientSession session : online.values()) {
            list.add(new UserInfo(session.getUsername(), session.getRemoteIp(), session.getLoginTime()));
        }
        list.sort((a, b) -> a.getUsername().compareToIgnoreCase(b.getUsername()));
        return list;
    }

    public boolean sendTo(String username, Frame frame) {
        ClientSession session = online.get(username);
        if (session == null) {
            return false;
        }
        session.send(frame);
        return true;
    }

    public void broadcast(Frame frame) {
        for (ClientSession session : online.values()) {
            session.send(frame);
        }
    }

    public void closeAll() {
        for (ClientSession session : new ArrayList<>(online.values())) {
            session.close();
        }
        online.clear();
    }
}
