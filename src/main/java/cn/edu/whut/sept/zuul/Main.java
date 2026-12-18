package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/** 启动控制台、单人桌面、本机服务、联机客户端或双窗口演示。 */
public final class Main {
    /** 入口类无需实例。 */
    private Main() {
    }

    /**
     * 无参启动保留原始控制台体验。
     *
     * @param args 可选的运行模式及参数，详见 README
     * @throws IOException 连接或输入输出失败
     * @throws SQLException 存档初始化或读取失败
     */
    public static void main(String[] args) throws IOException, SQLException {
        if (args.length == 0) {
            console(new GameEngine());
        } else if (args.length == 1 && args[0].equals("--solo")) {
            SoloDesktop.open("小林", Path.of("data", "campus.db"));
        } else if (args.length == 3 && args[0].equals("--solo")) {
            SoloDesktop.open(args[1], Path.of(args[2]));
        } else if (args.length == 3 && args[0].equals("--save")) {
            console(new PositionStore(Path.of(args[2])).resume(args[1], CampusMap.standard()));
        } else if (args.length == 3 && args[0].equals("--server")) {
            GameServer server = new GameServer(Integer.parseInt(args[1]), new PositionStore(Path.of(args[2])));
            Runtime.getRuntime().addShutdownHook(new Thread(server::close));
            server.start();
            System.out.println("Listening on 127.0.0.1:" + server.port());
        } else if (args.length == 3 && args[0].equals("--desktop")) {
            DesktopClient.open(args[1], Integer.parseInt(args[2]));
        } else if (args.length == 1 && args[0].equals("--demo")) {
            startDemo();
        } else {
            throw new IllegalArgumentException("Usage: java -jar zuul.jar [--solo [PLAYER DATABASE] | --save PLAYER DATABASE"
                    + " | --server PORT DATABASE | --desktop PLAYER PORT | --demo]");
        }
    }

    /**
     * 绑定控制台输入输出。
     *
     * @param engine 已准备的游戏会话
     * @throws IOException 命令读取失败
     */
    private static void console(GameEngine engine) throws IOException {
        new Game(engine, new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out).play();
    }

    /**
     * 在本机空闲端口启动服务，最后一个演示窗口关闭时释放服务。
     *
     * @throws IOException 监听失败
     * @throws SQLException 演示库初始化失败
     */
    private static void startDemo() throws IOException, SQLException {
        GameServer server = new GameServer(0, new PositionStore(Path.of("data", "demo.db")));
        server.start();
        AtomicInteger remaining = new AtomicInteger(2);
        Runnable close = () -> {
            if (remaining.decrementAndGet() == 0) {
                server.close();
            }
        };
        DesktopClient.open("小林", server.port(), close);
        DesktopClient.open("小周", server.port(), close);
    }
}
