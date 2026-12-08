# LAN-IM 局域网即时通信与文件传输系统

Java 17 + Swing + TCP Socket 实现的 C/S 局域网即时通信系统，课程设计项目，不依赖任何第三方库。

## 功能

- 用户注册、随机盐 + SHA-256 验证值、挑战应答登录
- 在线用户列表、私聊、群聊、离线消息
- 文件传输：8 KB 分块、服务端中继、MD5 校验、进度显示
- 聊天记录本地持久化、按会话搜索、导出 txt
- “我的收藏”：给自己发消息/文件，历史与其他会话隔离
- 服务端控制台：在线用户、运行日志、广播公告、踢下线

## 技术要点

- 自定义二进制帧：魔数 LANI + 版本 + 类型 + 长度 + 负载，解决 TCP 粘包/半包
- 线程池处理连接，ConcurrentHashMap 管理会话，putIfAbsent 防止重复登录
- 客户端网络事件投递到 Swing EDT，文件写盘放到后台执行器
- 口令不落盘、不明文传输；文件接收后校验 MD5；消息限流与帧长上限

## 工程结构

~~~text
src/com/cumt/lanim/common    协议常量、帧、编解码、公共数据类
src/com/cumt/lanim/server    服务端入口、会话、用户/离线存储、文件中继、控制台
src/com/cumt/lanim/client    客户端网络层、文件收发、本地聊天记录
src/com/cumt/lanim/client/ui 登录、主界面、私聊、历史记录、文件对话框
src/com/cumt/lanim/util      SHA-256/MD5、日志、界面主题
config/                      server.properties / client.properties
build.bat / run-server.bat / run-client.bat
~~~

## 运行

要求 JDK 17 或更高版本，Windows 10/11。

1. 双击 build.bat，看到 [OK] Compilation finished；
2. 双击 run-server.bat，等待“服务端启动成功，监听端口 8888”；
3. 双击 run-client.bat，服务器地址填 127.0.0.1，端口 8888；
4. 首次使用先注册账号，再登录。

服务端默认地址是分配范围内的 172.18.193.88。如果运行电脑没有配置该地址，服务端会回退监听全部网卡，客户端用 127.0.0.1 即可；在配置了该地址的虚拟机或实验机上，服务端日志会显示“已绑定”，客户端填 172.18.193.88。

## 截图

![主界面](docs/images/ui-main.png)

![私聊](docs/images/ui-chat.png)

![聊天记录](docs/images/ui-history.png)

![服务端控制台](docs/images/ui-server.png)

## 架构与用例

![架构](docs/images/fig4-1-architecture.png)

![用例](docs/images/fig3-1-usecase.png)

## 说明

课程报告、运行说明和完整压缩包随课程材料提交；本仓库只包含可运行工程、配置、脚本和界面截图，不包含 data、history、received 等运行数据。
