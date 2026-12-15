package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;

/** 为一个 Swing 窗口管理独立的 TCP 连接，收发均不阻塞界面线程。 */
public final class DesktopClient {
    /** 服务器按行发送 JSON 视图。 */
    private static final Gson JSON = new Gson();
    /** 窗口关闭时同时中止读写。 */
    private final Socket socket = new Socket();
    /** 保持点击和键盘命令的发送顺序。 */
    private final ExecutorService output = Executors.newSingleThreadExecutor();
    /** 每个连接只更新自己的窗口。 */
    private final CampusWindow window;

    /**
     * 在事件线程构建窗口，异步连接本机服务。
     *
     * @param name 玩家名
     * @param port 本机端口
     * @param onClose 窗口关闭后执行的清理操作
     */
    private DesktopClient(String name, int port, Runnable onClose) {
        window = new CampusWindow(name, "本机联机  ·  127.0.0.1:" + port, this::send, () -> {
            disconnect();
            onClose.run();
        });
        window.setVisible(true);
        new Thread(() -> receive(name, port), "zuul-reader").start();
    }

    /**
     * 异步打开一个独立的游戏窗口。
     *
     * @param name 玩家名
     * @param port 服务器端口
     */
    public static void open(String name, int port) {
        open(name, port, () -> { });
    }

    /**
     * 打开一个附带关闭通知的客户端，供双窗口演示使用。
     *
     * @param name 玩家名
     * @param port 服务器端口
     * @param onClose 窗口关闭回调
     */
    static void open(String name, int port, Runnable onClose) {
        if (port < 1 || port > 65535 || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("Invalid name or port");
        }
        SwingUtilities.invokeLater(() -> new DesktopClient(name, port, onClose));
    }

    /**
     * 写入玩家名，再持续接收服务器确认的视图。
     *
     * @param name 单行玩家名
     * @param port 本机端口
     */
    private void receive(String name, int port) {
        try {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 5000);
            writeLine(name);
            BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            String line;
            while ((line = input.readLine()) != null) {
                GameSnapshot snapshot = JSON.fromJson(line, GameSnapshot.class);
                if (snapshot == null) {
                    throw new IOException("Empty snapshot");
                }
                window.display(snapshot);
                if (snapshot.finished()) {
                    return;
                }
            }
            window.disconnected("服务器已关闭。请重新连接以恢复位置。");
        } catch (IOException | JsonParseException ex) {
            window.disconnected("连接失败，请检查本机服务器和端口。");
        } finally {
            disconnect();
        }
    }

    /**
     * 将用户操作交给单独的写线程。
     *
     * @param command 用户输入或按钮生成的命令
     */
    private synchronized void send(String command) {
        if (!output.isShutdown()) {
            output.execute(() -> {
                try {
                    writeLine(command);
                } catch (IOException ex) {
                    window.disconnected("发送失败，连接已关闭。");
                    disconnect();
                }
            });
        }
    }

    /**
     * 发送 UTF-8 文本，换行代表一次完整操作。
     *
     * @param line 单行文本
     * @throws IOException 连接中断
     */
    private void writeLine(String line) throws IOException {
        socket.getOutputStream().write((line + "\n").getBytes(UTF_8));
    }

    /** 可重复关闭，释放连接并停止待发送任务。 */
    private synchronized void disconnect() {
        output.shutdownNow();
        try {
            socket.close();
        } catch (IOException ex) {
            window.disconnected("无法正常关闭连接。");
        }
    }
}
