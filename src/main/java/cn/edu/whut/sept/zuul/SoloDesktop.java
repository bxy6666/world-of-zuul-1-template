package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;

/**
 * 单人桌面会话。菜单和地图只负责显示，游戏命令在同一后台线程内依次执行。
 *
 * <p>界面发出与控制台相同的命令，交由 {@link GameEngine#execute(String)} 完成分派。
 * 后台线程在 SQLite 写入返回后从引擎读取快照。若写入失败，画面保留原进度并显示失败原因。
 * 窗口只接收只读快照，不能直接修改玩家、背包或任务。</p>
 *
 * <p>会话先由菜单持有。成功进入校园后，清理线程的责任随之交给游戏窗口。
 * 任一时刻只有当前窗口会在关闭时调用 {@link ExecutorService#shutdown()}。</p>
 */
final class SoloDesktop {
    /** 玩家名对应数据库中的独立进度。 */
    private final String name;
    /** 单人存档位置。 */
    private final Path database;
    /** 依次检查存档、启动会话和执行玩家命令。 */
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    /** 本局的启动窗口。 */
    private final SoloMenu menu;
    /** 单人和联机共用的地图与操作区。 */
    private CampusWindow window;

    /**
     * 在 Swing 事件线程打开菜单。
     *
     * @param name 玩家名称
     * @param database 本地数据库
     * @throws IllegalArgumentException 玩家名为空、全为空白或含有控制字符
     */
    static void open(String name, Path database) {
        if (name == null || name.isBlank() || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("请输入单行玩家名称");
        }
        SwingUtilities.invokeLater(() -> new SoloDesktop(name, database));
    }

    /**
     * 创建菜单，显示后异步查询上次停留的地点。
     *
     * @param name 已验证的玩家名称
     * @param database 存档文件
     */
    private SoloDesktop(String name, Path database) {
        this.name = name;
        this.database = database;
        menu = new SoloMenu(name, this::inspect, this::launch);
        menu.addWindowListener(new java.awt.event.WindowAdapter() {
            /**
             * 关闭菜单时，若游戏窗口尚未接管会话，则停止接收后台任务。
             *
             * @param event 启动菜单已关闭的通知
             */
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                // 尚未完成交接时关掉菜单，迟到的查询结果不能再启动游戏窗口。
                if (window == null) {
                    worker.shutdown();
                }
            }
        });
        menu.setVisible(true);
        inspect();
    }

    /** 检查自动进度，不创建新玩家。 */
    private void inspect() {
        menu.busy("正在读取进度…");
        worker.execute(() -> {
            try {
                PositionStore store = new PositionStore(database);
                CampusMap map = CampusMap.standard();
                // 查询房间标识不会生成玩家，也不会把损坏的存档误判成首次启动。
                String room = store.load(name).map(id -> map.room(id).title()).orElse("");
                SwingUtilities.invokeLater(() -> menu.ready(room));
            } catch (SQLException | IllegalArgumentException failure) {
                SwingUtilities.invokeLater(menu::failed);
            }
        });
    }

    /**
     * 先恢复完整玩家状态，再切换游戏窗口。
     *
     * @param fresh 是否新建自动存档
     */
    private void launch(boolean fresh) {
        menu.busy("正在进入校园…");
        worker.execute(() -> {
            try {
                PositionStore store = new PositionStore(database);
                CampusMap map = CampusMap.standard();
                GameEngine engine = fresh ? store.newGame(name, map) : store.resume(name, map);
                Player player = engine.state().player();
                GameSnapshot initial = snapshot(engine, player.story().briefing(), false);
                SwingUtilities.invokeLater(() -> show(engine, initial));
            } catch (SQLException | IllegalArgumentException failure) {
                SwingUtilities.invokeLater(menu::failed);
            }
        });
    }

    /**
     * 接管菜单的后台线程，窗口关闭后完成已经提交的存档操作。
     *
     * @param engine 单人会话
     * @param initial 初始位置、物品和任务
     */
    private void show(GameEngine engine, GameSnapshot initial) {
        if (!menu.isDisplayable()) {
            return;
        }
        // 先设定新窗口再释放菜单，防止菜单的关闭事件提前终止命令队列。
        window = new CampusWindow(name, null,
                command -> worker.execute(() -> execute(engine, command)), worker::shutdown);
        window.display(initial);
        window.setLocationRelativeTo(menu);
        window.setVisible(true);
        menu.dispose();
    }

    /**
     * 处理一条按键或文本命令。
     *
     * @param engine 当前会话
     * @param command 英文命令
     */
    private void execute(GameEngine engine, String command) {
        // 即使玩家连续点击，下一条命令也只能看见上一条已经确认的状态。
        Room before = engine.state().room();
        CommandResult result = engine.execute(command);
        String message = before == result.room() ? result.message() : GameSnapshot.arrival(result);
        window.display(snapshot(engine, message, result.finished()));
        if (result.finished()) {
            SwingUtilities.invokeLater(window::dispose);
        }
    }

    /**
     * 用单人位置生成与联机端结构相同的画面。
     *
     * @param engine 最新会话
     * @param message 此次操作反馈
     * @param finished 是否已经退出
     * @return 窗口可直接展示的游戏快照
     */
    private GameSnapshot snapshot(GameEngine engine, String message, boolean finished) {
        Player player = engine.state().player();
        return GameSnapshot.from(player, Map.of(name, player.room().id()), message, finished, engine.saves());
    }
}
