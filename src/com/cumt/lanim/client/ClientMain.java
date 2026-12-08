package com.cumt.lanim.client;

import com.cumt.lanim.client.ui.LoginFrame;
import com.cumt.lanim.util.UiTheme;

import javax.swing.SwingUtilities;

/** 客户端启动入口。 */
public class ClientMain {

    public static void main(String[] args) {
        ClientConfig config = ClientConfig.load();
        UiTheme.install();
        SwingUtilities.invokeLater(() -> new LoginFrame(config).setVisible(true));
    }
}
