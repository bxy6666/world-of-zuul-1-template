package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;

/** 单人桌面会话。菜单和地图只负责显示，游戏命令在同一后台线程内依次执行。 */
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
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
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
        CommandResult result = engine.execute(command);
        window.display(snapshot(engine, result.message(), result.finished()));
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
