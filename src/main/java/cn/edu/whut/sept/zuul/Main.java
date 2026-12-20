package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 从同一个入口装配控制台、单人桌面和本机位置演示。
 * <p>无参数时保留模板的临时会话。{@code --save} 与 {@code --solo} 指定相同的玩家和
 * 数据库时可以接续进度。{@code --help} 和 {@code --version} 仅输出查询结果。
 * 这两种模式不加载地图、不打开窗口，也不创建存档目录。
 * <p>本机演示允许服务端指定端口 0，由系统分配可用端口。客户端需使用实际监听端口。
 *
 * @see PositionStore#resume(String, CampusMap)
 * @see GameEngine#execute(String)
 */
public final class Main {
    /** 正常帮助与参数错误共用一份启动说明。 */
    private static final String USAGE = """
            用法  java -jar <JAR> [启动参数]
              无参数                    临时控制台，退出后不保留进度
              --help                    显示本页并退出
              --version                 显示当前运行版本并退出
              --solo [PLAYER DATABASE]  单人桌面，默认使用小林和 data/campus.db
              --save PLAYER DATABASE    控制台自动保存和续玩
              --demo                    本机双窗口位置演示
              --server PORT DATABASE    本机服务，端口 0 至 65535，0 表示自动分配
              --desktop PLAYER PORT     连接本机服务，端口 1 至 65535
            PLAYER 为玩家名，DATABASE 为数据库文件路径。含空格的参数请用双引号括起。
            联机玩家名限 1 至 16 个字母、汉字、数字、下划线或短横线。
            """;

    /** 入口类无需实例。 */
    private Main() {
    }

    /** 已完成参数校验，等待执行的启动操作。 */
    @FunctionalInterface
    interface Launch {
        /**
         * 执行选定的启动模式。
         *
         * @throws IOException 连接或输入输出失败
         * @throws SQLException 存档初始化或读取失败
         */
        void run() throws IOException, SQLException;
    }

    /**
     * 无参启动保留原始控制台体验，参数错误时以状态码 2 退出。
     *
     * @param args 可选的运行模式及参数，详见 {@code --help}
     * @throws IOException 连接或输入输出失败
     * @throws SQLException 存档初始化或读取失败
     */
    public static void main(String[] args) throws IOException, SQLException {
        Launch action;
        try {
            action = parse(args);
        } catch (IllegalArgumentException error) {
            System.err.println("启动参数错误 · " + error.getMessage());
            System.err.print(USAGE);
            System.exit(2);
            return;
        }
        // 运行期间的存储、连接或界面错误需要保留原始原因，不能归入参数错误。
        action.run();
    }

    /**
     * 先校验所有参数，再由调用方启动对应的游戏模式或执行只读查询。
     * 单参数模式单独分派，避免把版本查询后的多余参数当作玩家名或路径使用。
     *
     * @param args 命令行参数
     * @return 尚未执行的启动操作
     * @throws IllegalArgumentException 模式、参数个数或参数值无效
     */
    static Launch parse(String... args) {
        if (args.length == 0) {
            return () -> console(new GameEngine());
        }
        if (args.length == 1) {
            return switch (args[0]) {
                case "--help" -> () -> System.out.print(USAGE);
                case "--version" -> () -> System.out.println(version());
                case "--solo" -> () -> SoloDesktop.open("小林", Path.of("data", "campus.db"));
                case "--demo" -> Main::startDemo;
                default -> throw new IllegalArgumentException("未知模式或缺少参数。");
            };
        }
        if (args.length != 3) {
            throw new IllegalArgumentException("请核对启动模式与参数个数。");
        }
        return switch (args[0]) {
            case "--solo", "--save" -> {
                String player = playerName(args[1]);
                Path file = database(args[2]);
                if (args[0].equals("--solo")) {
                    yield () -> SoloDesktop.open(player, file);
                }
                yield () -> console(new PositionStore(file).resume(player, CampusMap.standard()));
            }
            case "--server" -> {
                int port = port(args[1], 0);
                Path file = database(args[2]);
                yield () -> startServer(port, file);
            }
            case "--desktop" -> {
                String player = playerName(args[1]);
                if (!GameServer.acceptsName(player)) {
                    throw new IllegalArgumentException("联机玩家名限 1 至 16 个字母、汉字、数字、下划线或短横线。");
                }
                int port = port(args[2], 1);
                yield () -> DesktopClient.open(player, port);
            }
            default -> throw new IllegalArgumentException("未知模式或参数过多。");
        };
    }

    /**
     * 读取入口类所在包的发行版本。Maven 打包时将项目版本写入清单的
     * {@code Implementation-Version}，因此移动或重命名 JAR 不影响查询结果。
     * 在 IDE 或测试目录中直接加载类时通常没有清单，不能据此推断发行版本。
     *
     * @return 游戏名称及版本，未打包时显示开发版
     */
    private static String version() {
        String version = Main.class.getPackage().getImplementationVersion();
        return "World of Zuul " + (version == null || version.isBlank() ? "开发版" : version);
    }

    /**
     * 校验玩家名，原样保留已有存档的名称。
     *
     * @param name 命令行中的玩家名
     * @return 有效的玩家名
     */
    private static String playerName(String name) {
        if (name.isBlank() || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("玩家名不能为空或包含换行符。");
        }
        return name;
    }

    /**
     * 解析数据库路径，不创建文件或目录。
     *
     * @param value 原始文件路径
     * @return 本平台可解析的路径
     */
    private static Path database(String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("数据库路径不能为空。");
        }
        try {
            return Path.of(value);
        } catch (InvalidPathException error) {
            throw new IllegalArgumentException("请指定有效的数据库文件路径。", error);
        }
    }

    /**
     * 校验十进制端口号。
     *
     * @param value 输入的端口
     * @param minimum 本模式允许的最小端口
     * @return 可用范围内的端口号
     */
    private static int port(String value, int minimum) {
        String message = "端口必须是 " + minimum + " 至 65535 的整数。";
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(message, error);
        }
        if (number < minimum || number > 65535) {
            throw new IllegalArgumentException(message);
        }
        return number;
    }

    /**
     * 启动本机服务并显示实际监听端口。
     *
     * @param port 监听端口，0 表示自动分配
     * @param file 服务端数据库路径
     * @throws IOException 无法监听端口
     * @throws SQLException 存档初始化失败
     */
    private static void startServer(int port, Path file) throws IOException, SQLException {
        GameServer server = new GameServer(port, new PositionStore(file));
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        server.start();
        System.out.println("Listening on 127.0.0.1:" + server.port());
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
        // 两个窗口各报告一次关闭，先关闭的一方不能中断另一方的连接。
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
