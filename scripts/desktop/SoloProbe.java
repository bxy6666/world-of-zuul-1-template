package cn.edu.whut.sept.zuul;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/** 通过 Swing 的真实按钮、输入框和双列清单操作本地会话。截图只绘制组件内容。 */
public final class SoloProbe {
    /** 重启、续玩与新游戏共用的玩家姓名。 */
    private static final String NAME = "小林";
    /** 保存界面验收截图的目录。 */
    private static Path out;
    /** 从地图组件读取当前快照的字段，用于区分操作前后的界面状态。 */
    private static Field viewField;
    /** 本次验收独占的临时数据库文件。 */
    private static Path file;

    /**
     * 启动一次独立的桌面验收，失败时也释放所有窗口。
     *
     * @param args 截图目录、临时存档根目录
     * @throws Exception 路线、界面或存档验证失败
     */
    public static void main(String[] args) throws Exception {
        out = Files.createDirectories(Path.of(args[0]));
        Path runs = Files.createDirectories(Path.of(args[1]));
        file = Files.createTempDirectory(runs, "solo-").resolve("campus.db");
        viewField = java.util.Arrays.stream(CampusPanel.class.getDeclaredFields())
                .filter(f -> f.getType() == GameSnapshot.class).findFirst().orElseThrow();
        viewField.setAccessible(true);
        try {
            unavailableDatabase();
            run();
        } finally {
            edt(() -> {
                for (Window window : Window.getWindows()) if (window.isDisplayable()) window.dispose();
                return null;
            });
        }
        System.out.println("PASS unreadable database retry, separate database, menu, blocked entry, failed and successful repair, cancellation, resume, slot 1 save and reload, keypad, ending and reset.");
    }

    /**
     * 用同名目录阻止建库，核对继续按钮停用，移开目录后可在原菜单重试。
     *
     * @throws Exception 临时目录操作或菜单交互失败
     */
    private static void unavailableDatabase() throws Exception {
        Path blocked = Files.createDirectory(file.resolveSibling("blocked.db"));
        Main.main(new String[] {"--solo", NAME, blocked.toString()});
        await(() -> button(SoloMenu.class, "重新读取") != null
                && button(SoloMenu.class, "重新读取").isEnabled(), "retry after DB failure");
        check(!edt(() -> button(SoloMenu.class, "继续游戏").isEnabled()), "Unreadable save opened");
        Files.move(blocked, file.resolveSibling("moved"));
        click(SoloMenu.class, "重新读取");
        await(() -> button(SoloMenu.class, "新游戏") != null
                && button(SoloMenu.class, "新游戏").isEnabled(), "retrying after DB path repair");
        check(Files.isRegularFile(blocked), "Retry did not open a database");
        click(SoloMenu.class, "退出");
        await(() -> window(SoloMenu.class) == null, "exit menu");
    }

    /**
     * 沿单人路线验收门禁、维修、续玩、手动读档和通关，最后重开游戏核对保留项。
     *
     * @throws Exception 路线中的界面交互、存档读写或截图失败
     */
    private static void run() throws Exception {
        menu(false);
        shot(SoloMenu.class, "01-new-menu");
        click(SoloMenu.class, "新游戏");
        next(null, "outside");
        enlargeMap();
        shot(CampusWindow.class, "06-campus-start");
        action("← 西", "pub");
        GameSnapshot noCard = action("刷卡开仓", "pub");
        check(noCard.message().contains("门禁卡") && noCard.flags().isEmpty(), "Wrong locked door feedback");
        action("东 →", "outside");
        action("南 ↓", "lab");
        action("询问值班员", "lab");
        click(CampusWindow.class, "放大近景");
        shot(CampusWindow.class, "15-lab");
        action("东 →", "office");
        shot(CampusWindow.class, "16-card-on-desk");
        action("拾取门禁卡", "office");
        shot(CampusWindow.class, "17-card-in-bag");
        press(CampusWindow.class, KeyEvent.VK_M);
        await(() -> button(CampusWindow.class, "放大近景") != null, "map restored");
        GameSnapshot beforeRepair = action("东 →", "power");
        GameSnapshot missing = action("维修配电柜", "power");
        check(missing.message().contains("工具箱") && missing.message().contains("保险丝"),
                "Both missing parts must be reported");
        check(!missing.flags().contains(Story.Flag.POWERED), "Missing materials restored power");
        sameProgress(beforeRepair, missing, "Rejected repair");
        shot(CampusWindow.class, "07-missing-parts");
        action("← 西", "office");
        action("← 西", "lab");
        action("北 ↑", "outside");
        action("← 西", "pub");
        action("刷卡开仓", "pub");
        action("进入地下仓库", "warehouse");
        action("拾取保险丝", "warehouse");
        action("北 ↑", "pub");
        action("东 →", "outside");
        action("东 →", "theater");
        inventorySelection();
        cancelDropAll();
        action("拾取笔记", "theater");
        action("阅读笔记", "theater");
        action("北 ↑", "library");
        action("核对馆藏", "library");
        click(CampusWindow.class, "放大近景");
        shot(CampusWindow.class, "18-library");
        click(CampusWindow.class, "放大地图");
        action("← 西", "activity");
        action("拾取工具箱", "activity");
        action("东 →", "library");
        action("南 ↓", "theater");
        action("← 西", "outside");
        action("南 ↓", "lab");
        action("东 →", "office");
        action("东 →", "power");
        GameSnapshot repaired = action("维修配电柜", "power");
        check(repaired.flags().contains(Story.Flag.POWERED), "Power not restored");
        check(repaired.inventory().carried().stream().noneMatch(item -> item.name().equals("fuse"))
                && repaired.inventory().carried().stream().anyMatch(item -> item.name().equals("toolkit")),
                "Repair must consume only the fuse");
        shot(CampusWindow.class, "08-restored-power");
        GameSnapshot saved = manual(true);
        sameProgress(repaired, saved, "Manual save");
        close(CampusWindow.class);
        menu(true);
        shot(SoloMenu.class, "02-continue-menu");
        click(SoloMenu.class, "新游戏");
        shot(JDialog.class, "03-confirm");
        click(JDialog.class, "取消");
        await(() -> window(JDialog.class) == null, "cancel");
        check(new PositionStore(file).load(NAME).orElseThrow().equals("power"), "Cancel lost save");
        click(SoloMenu.class, "继续游戏");
        GameSnapshot resumed = next(null, "power");
        enlargeMap();
        sameProgress(saved, resumed, "Automatic resume");
        // 必须先离开配电室，才能区分真正读回槽位与仅返回确认文案。
        action("← 西", "office");
        check(new PositionStore(file).load(NAME).orElseThrow().equals("office"), "Automatic save did not move");
        GameSnapshot loaded = manual(false);
        sameProgress(saved, loaded, "Manual load");
        check(new PositionStore(file).load(NAME).orElseThrow().equals("power"), "Load did not refresh auto save");
        action("← 西", "office");
        action("← 西", "lab");
        action("北 ↑", "outside");
        action("东 →", "theater");
        action("北 ↑", "library");
        GameSnapshot locked = action("东 →", "data");
        click(CampusWindow.class, "输入密码");
        click(JDialog.class, "退格");
        click(JDialog.class, "1");
        check(!edt(() -> button(JDialog.class, "确认").isEnabled()), "Incomplete code is accepted");
        click(JDialog.class, "取消");
        await(() -> window(JDialog.class) == null, "close keypad");
        check(edt(SoloProbe::view) == locked, "Cancel must not dispatch");
        click(CampusWindow.class, "输入密码");
        for (String key : List.of("8", "清空", "0", "0", "0", "1", "退格", "0", "7", "确认")) {
            click(JDialog.class, key);
        }
        GameSnapshot wrong = next(locked, "data");
        check(wrong.message().contains("密码错误") && !wrong.flags().contains(Story.Flag.AUTHORIZED),
                "Leading zeros or invalid code changed authorization");
        click(CampusWindow.class, "输入密码");
        for (int code : new int[] {KeyEvent.VK_8, KeyEvent.VK_DELETE, KeyEvent.VK_3, KeyEvent.VK_NUMPAD1,
                KeyEvent.VK_5, KeyEvent.VK_BACK_SPACE, KeyEvent.VK_4, KeyEvent.VK_NUMPAD2}) {
            press(JDialog.class, code);
        }
        shot(JDialog.class, "04-keypad");
        SwingUtilities.invokeLater(() -> ((JDialog) window(JDialog.class)).getRootPane().getDefaultButton().doClick(0));
        GameSnapshot accepted = next(wrong, "data");
        check(accepted.flags().contains(Story.Flag.AUTHORIZED), "Valid code rejected");
        action("进入中央控制室", "control");
        GameSnapshot complete = action("恢复系统", "control");
        check(complete.ending() != null && complete.ending().explored() == 11 && complete.ending().steps() == 28
                && complete.ending().awards().containsAll(List.of("点亮校园", "档案解谜者", "守夜人")), "Missing ending");
        shot(JDialog.class, "05-ending");
        click(JDialog.class, "继续探索");
        await(() -> window(JDialog.class) == null, "dismiss ending");
        click(CampusWindow.class, "通关结算");
        click(JDialog.class, "继续探索");
        await(() -> window(JDialog.class) == null, "review ending");
        setLargeFont(complete);
        close(CampusWindow.class);
        menu(true);
        click(SoloMenu.class, "新游戏");
        click(JDialog.class, "确认新游戏");
        GameSnapshot restarted = next(null, "outside");
        check(restarted.flags().isEmpty() && restarted.ending() == null && restarted.visited().size() == 1,
                "Fresh start has old state");
        check(restarted.saves().slots().get(0).occupied()
                && restarted.saves().slots().get(0).room().equals("配电室"), "Reset removed manual progress");
        verifyCompactView(restarted);
        verifyControls();
        close(CampusWindow.class);
    }

    /**
     * 在独立的新局覆盖原实验的显示要求，避免额外步数改变主线结算。
     *
     * @throws Exception 窗口操作、命令响应或图片记录失败
     */
    private static void verifyControls() throws Exception {
        enlargeMap();
        edt(() -> {
            for (String command : List.of("look", "back", "items", "quest", "talk", "hint", "map", "save",
                    "stats", "help", "quit", "go east", "go west", "go south")) {
                var control = (JButton) find(window(CampusWindow.class),
                        c -> c instanceof JButton b && command.equals(b.getName()) && b.isShowing());
                check(control != null && command.equals(control.getClientProperty("zuul.command")),
                        "Missing visible command " + command);
            }
            return null;
        });
        GameSnapshot observed = action("观察", "outside");
        check(observed.message().contains("Exits:") && observed.message().contains("lamp (600 g)")
                && observed.message().contains("campus map (100 g)"), "Missing room or item description");
        verifyLog("look", observed);
        shot(CampusWindow.class, "19-look");
        click(CampusWindow.class, "背包");
        GameSnapshot items = next(observed, "outside");
        check(items.message().contains("房间合计 ") && items.message().contains("背包 0 / 10000 g"), "Weight totals");
        verifyLog("items", items);
        edt(() -> {
            JList<?> ground = itemList(window(InventoryDialog.class), "地面物品");
            selectItem(ground, "lamp");
            var row = ground.getCellBounds(ground.getSelectedIndex(), ground.getSelectedIndex());
            ground.dispatchEvent(new MouseEvent(ground, MouseEvent.MOUSE_CLICKED, 0, 0, row.x + 5, row.y + 5,
                    2, false, MouseEvent.BUTTON1));
            return null;
        });
        GameSnapshot picked = next(items, "outside");
        check(picked.inventory().carried().stream().anyMatch(i -> i.name().equals("lamp")), "Double-click lost item");
        verifyLog("take lamp", picked);
        press(InventoryDialog.class, KeyEvent.VK_ESCAPE);
        await(() -> window(InventoryDialog.class) == null, "Esc closes backpack");
        click(CampusWindow.class, "展开记录");
        await(() -> window(JDialog.class) != null, "full transcript");
        String copy = edt(() -> ((JTextArea) find(window(JDialog.class), JTextArea.class::isInstance)).getText());
        check(copy.contains("› items") && copy.contains("› look") && copy.contains("› take lamp")
                && copy.contains("lamp (600 g)") && copy.contains("背包 0 / 10000 g"), "Transcript missing details");
        shot(JDialog.class, "24-commands");
        press(JDialog.class, KeyEvent.VK_ESCAPE);
        await(() -> window(JDialog.class) == null, "close transcript");
        click(CampusWindow.class, "动效开");
        await(() -> button(CampusWindow.class, "动效关") != null, "motion off");
        GameSnapshot lab = mapClick(377, 713, "lab");
        verifyLog("go south", lab);
        press(CampusWindow.class, KeyEvent.VK_D);
        GameSnapshot office = next(lab, "office");
        verifyLog("go east", office);
        click(CampusWindow.class, "路线");
        GameSnapshot map = next(office, "office");
        check(map.message().contains("当前位置 管理办公室"), "Missing map summary");
        edt(() -> {
            JList<?> stops = (JList<?>) find(window(JDialog.class), JList.class::isInstance);
            stops.setSelectedIndex(1);
            return null;
        });
        shot(JDialog.class, "20-route");
        click(JDialog.class, "返回 2 步");
        GameSnapshot gate = next(map, "outside");
        verifyLog("back 2", gate);
        check(gate.history().isEmpty() && gate.message().contains("已返回 2 步"), "Invalid route");
        GameSnapshot pub = mapClick(158, 436, "pub");
        GameSnapshot blocked = mapClick(119, 694, "pub");
        sameProgress(pub, blocked, "Locked building");
        check(blocked.message().contains("已锁"), "Locked route needs a reason");
        shot(CampusWindow.class, "21-locked");
        click(CampusWindow.class, "动效关");
        click(CampusWindow.class, "放大近景");
        click(CampusWindow.class, "北 ↑");
        await(() -> view().message().startsWith("异常传送室 →"), "portal arrival");
        GameSnapshot arrival = edt(SoloProbe::view);
        check(List.of("outside", "theater", "lab", "office").contains(arrival.roomId()), "Unsafe portal destination");
        verifyLog("go north", arrival);
        shot(CampusWindow.class, "22-portal");
        GameSnapshot back = action("返回", "pub");
        verifyLog("back", back);
        check(back.history().equals(pub.history()), "Portal cannot be a back stop");
        shot(CampusWindow.class, "23-pub");
        System.out.println("PASS command labels, echo, look, items, double-click, keyboard, map, locks, portal and back.");
    }

    /**
     * 从真实地图控件的尺寸还原一个地标的鼠标位置。
     *
     * @param x 设计图横坐标
     * @param y 设计图纵坐标
     * @param expected 移动完成或受阻后的位置
     * @return 反馈快照
     * @throws Exception 点击或响应失败
     */
    private static GameSnapshot mapClick(int x, int y, String expected) throws Exception {
        GameSnapshot before = edt(SoloProbe::view);
        edt(() -> {
            var map = (CampusPanel) find(window(CampusWindow.class), CampusPanel.class::isInstance);
            double scale = map.scale(1000, 850);
            int px = (int) (map.getWidth() / 2.0 + (x - 500) * scale);
            int py = (int) (map.getHeight() / 2.0 + (y - 425) * scale);
            map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, 0, 0, px, py, 1, false, MouseEvent.BUTTON1));
            return null;
        });
        return next(before, expected);
    }

    /**
     * 在无实体键盘的持续集成环境下直接激活 Swing 绑定。
     *
     * @param type 目标窗口类型
     * @param key 按键码
     * @throws Exception 绑定缺失、失效或响应超时
     */
    private static void press(Class<?> type, int key) throws Exception {
        await(() -> window(type) != null, "key target");
        edt(() -> {
            var frame = (RootPaneContainer) window(type);
            var stroke = KeyStroke.getKeyStroke(key, 0);
            var listener = frame.getRootPane().getActionForKeyStroke(stroke);
            if (listener == null) {
                listener = ((JComponent) frame.getContentPane()).getActionForKeyStroke(stroke);
            }
            check(listener != null, "Missing binding " + stroke);
            listener.actionPerformed(new ActionEvent(frame, ActionEvent.ACTION_PERFORMED, stroke.toString()));
            return null;
        });
    }

    /**
     * 核对已派发的命令紧接完整反馈。自动保存后缀仅在桌面上省略。
     *
     * @param command 已执行的英文命令
     * @param frame 相应的引擎反馈
     * @throws Exception 事件线程读取失败
     */
    private static void verifyLog(String command, GameSnapshot frame) throws Exception {
        String log = edt(() -> ((JTextArea) find(window(CampusWindow.class), JTextArea.class::isInstance)).getText());
        check(log.endsWith("› " + command + "\n" + CampusWindow.feedback(frame.message()).strip())
                && !log.contains(" · 已保存"), "Command echo or details lost: " + command);
    }

    /**
     * 在阶梯教室切换地面笔记和背包门禁卡，核对清空选中项时的按钮与详情。
     *
     * @throws Exception 背包组件操作或截图失败
     */
    private static void inventorySelection() throws Exception {
        click(CampusWindow.class, "背包");
        await(() -> window(InventoryDialog.class) != null && view().message().startsWith("房间合计 "), "open inventory");
        edt(() -> {
            Window root = window(InventoryDialog.class);
            // 即使随机饼干与笔记同时出现，也为最长一行留足宽度。
            root.setSize(860, root.getHeight());
            root.validate();
            root.setLocationRelativeTo(null);
            JList<?> ground = itemList(root, "地面物品");
            JList<?> bag = itemList(root, "随身背包");
            selectItem(ground, "notebook");
            check(button(InventoryDialog.class, "拾取").isEnabled(), "Cannot pick up the selected notebook");
            ground.clearSelection();
            checkNoSelection(root);
            selectItem(ground, "notebook");
            selectItem(bag, "keycard");
            check(ground.isSelectionEmpty() && button(InventoryDialog.class, "放下").isEnabled()
                    && button(InventoryDialog.class, "使用").isEnabled(), "Selection did not switch to keycard");
            return null;
        });
        shot(InventoryDialog.class, "11-keycard-selected");
        edt(() -> {
            Window root = window(InventoryDialog.class);
            itemList(root, "随身背包").clearSelection();
            checkNoSelection(root);
            return null;
        });
        shot(InventoryDialog.class, "12-selection-cleared");
        click(InventoryDialog.class, "返回地图");
        await(() -> window(InventoryDialog.class) == null, "close inventory");
        System.out.println("PASS ground and bag deselection, cross-column selection and disabled actions.");
    }

    /**
     * 按组件名区分地面与背包两列清单。
     *
     * @param root 当前背包窗口
     * @param name 清单组件名
     * @return 匹配的可见清单，未找到时返回 {@code null}
     */
    private static JList<?> itemList(Window root, String name) {
        return (JList<?>) find(root, c -> c instanceof JList<?> && name.equals(c.getName()) && c.isShowing());
    }

    /**
     * 随机饼干可能改变行序，按物品标识定位要选中的行。
     *
     * @param list 地面或背包清单
     * @param name 物品标识
     * @throws AssertionError 清单中缺少目标物品
     */
    private static void selectItem(JList<?> list, String name) {
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (list.getModel().getElementAt(i) instanceof Item item && name.equals(item.name())) {
                list.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("Missing item " + name);
    }

    /**
     * 确认取消选择后禁用拾取和使用按钮，并清除上一件物品的详情。
     *
     * @param root 显示物品详情的背包窗口
     */
    private static void checkNoSelection(Window root) {
        JButton pickup = button(InventoryDialog.class, "拾取");
        JButton use = button(InventoryDialog.class, "使用");
        check(pickup != null && !pickup.isEnabled() && use != null && !use.isEnabled(),
                "Transfer and use must be disabled after clearing a selection");
        check(find(root, c -> c instanceof JLabel label && "选择物品查看详情".equals(label.getText())
                && label.isShowing()) != null, "Stale item details");
    }

    /**
     * 用全角空格和大写参数触发清空背包确认，取消后再查询任务以核对物品未变。
     *
     * @throws Exception 命令输入、确认框操作或截图失败
     */
    private static void cancelDropAll() throws Exception {
        GameSnapshot before = edt(SoloProbe::view);
        check(!before.inventory().carried().isEmpty(), "Drop confirmation requires a nonempty bag");
        edt(() -> {
            commandField().setText("drop\u3000ALL");
            return null;
        });
        click(CampusWindow.class, "发送");
        await(() -> window(JDialog.class) instanceof JDialog dialog && "确认放下".equals(dialog.getTitle()),
                "confirmation for drop with a full-width space");
        shot(JDialog.class, "13-drop-confirm");
        click(JDialog.class, "取消");
        await(() -> window(JDialog.class) == null, "cancel drop");
        check(edt(SoloProbe::view) == before, "Cancel dispatched a drop");
        GameSnapshot after = action("任务", "theater");
        sameProgress(before, after, "Cancel drop all");
        check(after.message().contains("停电之夜"), "Expected quest response after cancellation");
        System.out.println("PASS drop U+3000 ALL confirmation and unchanged inventory after cancellation.");
    }

    /**
     * 在当前游戏窗口查找用于发送命令的输入框。
     *
     * @return 可见的命令输入框，未找到时返回 {@code null}
     */
    private static JTextField commandField() {
        return (JTextField) find(window(CampusWindow.class), c -> c instanceof JTextField && c.isShowing());
    }

    /**
     * 通关后改用 18 号字，核对设置写入时游戏进度不变。
     *
     * @param before 修改字号前的通关快照
     * @throws Exception 存档窗口操作或等待设置生效失败
     */
    private static void setLargeFont(GameSnapshot before) throws Exception {
        click(CampusWindow.class, "存档");
        click(SaveDialog.class, "18");
        GameSnapshot changed = next(before, "control");
        check(changed.saves().fontSize() == 18, "Font size not saved");
        sameProgress(before, changed, "Font change");
        click(SaveDialog.class, "返回地图");
        await(() -> window(SaveDialog.class) == null, "return after font change");
    }

    /**
     * 缩到最小窗口，检查新游戏沿用 18 号字，且输入区和中文任务反馈仍可见。
     *
     * @param before 重新开局后的初始快照
     * @throws Exception 调整窗口、查询任务或截图失败
     */
    private static void verifyCompactView(GameSnapshot before) throws Exception {
        check(before.saves().fontSize() == 18, "New game lost the chosen font size");
        edt(() -> {
            Window root = window(CampusWindow.class);
            root.setSize(root.getMinimumSize());
            root.validate();
            root.setLocationRelativeTo(null);
            return null;
        });
        shot(CampusWindow.class, "14-minimum-font-18");
        GameSnapshot reply = action("任务", "outside");
        sameProgress(before, reply, "Compact view quest");
        check(reply.message().contains("值班员"), "Missing Chinese feedback at minimum size");
        edt(() -> {
            Window root = window(CampusWindow.class);
            JTextArea log = (JTextArea) find(root, c -> c instanceof JTextArea && c.isShowing());
            check(root.getSize().equals(root.getMinimumSize()), "Window did not reach minimum size");
            check(log.getFont().getSize() == 18 && commandField().getFont().getSize() == 18,
                    "Log and input must both use size 18");
            check(log.getParent() instanceof JViewport viewport
                    && viewport.getExtentSize().height >= log.getFontMetrics(log.getFont()).getHeight()
                    && log.getText().contains(reply.message()), "Feedback area cannot show a full line");
            check(commandField().getVisibleRect().width > 0 && commandField().getVisibleRect().height > 0
                    && button(CampusWindow.class, "发送").getVisibleRect().width > 0, "Command controls clipped");
            System.out.println("PASS minimum window " + root.getWidth() + "x" + root.getHeight()
                    + ", size 18 input and Chinese feedback.");
            return null;
        });
    }

    /**
     * 按内容区调整地图窗口高度，让反馈区显示整数行文字。
     *
     * @throws Exception 事件线程调整布局失败或等待中断
     */
    private static void enlargeMap() throws Exception {
        edt(() -> {
            Window root = window(CampusWindow.class);
            Insets trim = root.getInsets();
            root.setSize(1152 + trim.left + trim.right, 802 + trim.top + trim.bottom);
            root.validate();
            // 按真实字体高度留下整数行，避免滚动记录顶端只露出半行。
            var log = (javax.swing.JTextArea) find(root,
                    component -> component instanceof javax.swing.JTextArea area && area.isShowing());
            if (log != null && log.getParent() instanceof javax.swing.JViewport viewport) {
                int height = log.getFontMetrics(log.getFont()).getHeight();
                int remainder = viewport.getExtentSize().height % height;
                root.setSize(root.getWidth(), root.getHeight() + (height - remainder) % height);
                root.validate();
            }
            root.setLocationRelativeTo(null);
            return null;
        });
    }

    /**
     * 操作一号手动档，等待存档面板刷新并核对其他两档仍为空。
     *
     * @param save 为 {@code true} 时保存，否则读取
     * @return 操作完成后位于配电室的快照
     * @throws Exception 存档交互、等待快照或截图失败
     */
    private static GameSnapshot manual(boolean save) throws Exception {
        GameSnapshot before = edt(SoloProbe::view);
        String choice = save ? "save1" : "load1";
        click(CampusWindow.class, "存档");
        await(() -> byName(choice) != null && byName(choice).isEnabled(), "enabled " + choice);
        if (save) check(!edt(() -> byName("load1").isEnabled()), "Empty slot was loadable");
        SwingUtilities.invokeLater(() -> byName(choice).doClick(0));
        GameSnapshot after = next(before, "power");
        String expected = save ? "手动存档已保存" : "已读取手动存档";
        check(after.message().contains(expected) && after.message().contains("槽位 1"),
                "Unexpected save response " + after.message());
        SaveView.Slot first = after.saves().slots().get(0);
        check(first.occupied() && first.room().equals("配电室") && first.number() == 1,
                "Missing manual slot 1");
        check(after.saves().slots().subList(1, 3).stream().noneMatch(SaveView.Slot::occupied),
                "Unexpected changes to other slots");
        await(() -> byName("load1") != null && byName("load1").isEnabled(), "slot refresh");
        shot(SaveDialog.class, save ? "09-manual-save" : "10-manual-load");
        click(SaveDialog.class, "返回地图");
        await(() -> window(SaveDialog.class) == null, "return to map");
        return after;
    }

    /**
     * 按组件名定位存档面板中指定槽位的按钮。
     *
     * @param name 带槽号的组件名
     * @return 可见的目标按钮，窗口或按钮未显示时返回 {@code null}
     */
    private static JButton byName(String name) {
        Window root = window(SaveDialog.class);
        return root == null ? null : (JButton) find(root,
                c -> c instanceof JButton button && name.equals(button.getName()) && button.isShowing());
    }

    /**
     * 比较玩家、地点、任务、探索记录、回退路线、物品和结局，允许提示文字与设置变化。
     *
     * @param expected 操作前或存档时的快照
     * @param actual 操作后取得的快照
     * @param step 进度不符时报告的操作名称
     */
    private static void sameProgress(GameSnapshot expected, GameSnapshot actual, String step) {
        check(expected.player().equals(actual.player()) && expected.roomId().equals(actual.roomId())
                && expected.flags().equals(actual.flags()) && expected.visited().equals(actual.visited())
                && expected.history().equals(actual.history()) && expected.inventory().equals(actual.inventory())
                && java.util.Objects.equals(expected.ending(), actual.ending()), step + " changed progress");
    }

    /**
     * 打开本地菜单，等待读档结束后核对能否继续游戏。
     *
     * @param saved 是否应有可继续的自动进度
     * @throws Exception 菜单启动或读取按钮状态失败
     */
    private static void menu(boolean saved) throws Exception {
        Main.main(new String[] {"--solo", NAME, file.toString()});
        await(() -> button(SoloMenu.class, "新游戏") != null && button(SoloMenu.class, "新游戏").isEnabled(),
                "new game enabled");
        check(edt(() -> button(SoloMenu.class, "继续游戏").isEnabled()) == saved, "Continue state");
    }

    /**
     * 在事件线程释放窗口并等待它从可见窗口列表中消失。
     *
     * @param type 要关闭的窗口类型
     * @throws Exception 关闭窗口或等待窗口消失失败
     */
    private static void close(Class<?> type) throws Exception {
        edt(() -> {window(type).dispose(); return null;});
        await(() -> window(type) == null, "close " + type.getName());
    }

    /**
     * 单击游戏窗口中的操作按钮并核对反馈所处的房间。
     *
     * @param label 按钮文字
     * @param expected 操作后的预期房间标识
     * @return 点击后收到的新快照
     * @throws Exception 查找按钮或等候游戏响应失败
     */
    private static GameSnapshot action(String label, String expected) throws Exception {
        GameSnapshot before = edt(SoloProbe::view);
        click(CampusWindow.class, label);
        return next(before, expected);
    }

    /**
     * 等待新快照，核对所在房间、游戏是否继续以及是否出现存档错误。
     *
     * @param before 前一帧快照，首次进入游戏时为 {@code null}
     * @param expected 预期房间标识
     * @return 通过检查的最新快照
     * @throws Exception 读取地图快照或等待刷新失败
     */
    private static GameSnapshot next(GameSnapshot before, String expected) throws Exception {
        await(() -> view() != null && view() != before, "arrived at " + expected);
        GameSnapshot after = edt(SoloProbe::view);
        check(after.roomId().equals(expected) && !after.finished() && !after.message().startsWith("Save failed"),
                "Expected " + expected + ", received " + after);
        System.out.println("[" + after.roomId() + "] " + after.message());
        return after;
    }

    /**
     * 读取地图组件正在显示的游戏状态。
     *
     * @return 当前快照，窗口尚未出现或快照未就绪时返回 {@code null}
     * @throws Exception 无法读取地图组件的快照字段
     */
    private static GameSnapshot view() throws Exception {
        Window game = window(CampusWindow.class);
        return game == null ? null : (GameSnapshot) viewField.get(find(game, CampusPanel.class::isInstance));
    }

    /**
     * 等按钮可用后异步触发点击，避免模态对话框阻塞后续操作。
     *
     * @param type 按钮所在的窗口类型
     * @param title 按钮显示文字
     * @throws Exception 等待按钮可用时事件线程执行失败或等待中断
     */
    private static void click(Class<?> type, String title) throws Exception {
        await(() -> button(type, title) != null && button(type, title).isEnabled(), "button " + title);
        SwingUtilities.invokeLater(() -> button(type, title).doClick(0));
    }

    /**
     * 从指定类型的窗口中按显示文字查找按钮。
     *
     * @param type 目标窗口类型
     * @param title 按钮显示文字
     * @return 首个可见的匹配按钮，未找到时返回 {@code null}
     */
    private static JButton button(Class<?> type, String title) {
        Window root = window(type);
        return root == null ? null : (JButton) find(root,
            c -> c instanceof JButton button && (title.equals(button.getText())
                    || directionName(title).equals(button.getName())) && button.isShowing());
    }

    /**
     * 罗盘展示目的地名称，通过稳定的命令名定位对应方向。
     *
     * @param title 线路表中的方向标签
     * @return 方向命令，普通按钮返回非命令标记
     */
    private static String directionName(String title) {
        return switch (title) {
            case "← 西" -> "go west";
            case "东 →" -> "go east";
            case "北 ↑" -> "go north";
            case "南 ↓" -> "go south";
            default -> "#";
        };
    }

    /**
     * 按组件树的深度优先顺序查找子组件。
     *
     * @param root 开始查找的容器，本身不参与匹配
     * @param match 组件筛选条件
     * @return 第一个符合条件的后代组件，未找到时返回 {@code null}
     */
    private static Component find(Container root, Predicate<Component> match) {
        for (Component c : root.getComponents()) {
            if (match.test(c)) return c;
            if (c instanceof Container nested) {
                Component child = find(nested, match);
                if (child != null) return child;
            }
        }
        return null;
    }

    /**
     * 查找已显示的指定类型窗口。
     *
     * @param type 可接受的窗口类型
     * @return 首个匹配的可见窗口，未找到时返回 {@code null}
     */
    private static Window window(Class<?> type) {
        for (Window w : Window.getWindows()) if (type.isInstance(w) && w.isShowing()) return w;
        return null;
    }

    /**
     * 在事件线程轮询界面条件，轮询间隔由验收线程负责等待。
     *
     * @param condition 界面就绪时返回 {@code true} 的检查
     * @param title 超时信息中显示的操作名称
     * @throws Exception 条件执行失败或等待中断
     * @throws AssertionError 轮询期限内条件一直未满足
     */
    private static void await(Callable<Boolean> condition, String title) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (edt(condition)) return;
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out awaiting " + title);
    }

    /**
     * 将组件操作交给 Swing 事件线程，验收线程最多等待 12 秒。
     *
     * @param <T> 操作返回值类型
     * @param call 在事件线程执行的操作
     * @return 操作的返回值
     * @throws Exception 事件处理失败、等待中断或超时
     */
    private static <T> T edt(Callable<T> call) throws Exception {
        FutureTask<T> task = new FutureTask<>(call);
        SwingUtilities.invokeLater(task);
        return task.get(12, TimeUnit.SECONDS);
    }

    /**
     * 发现结果偏离预期时立即终止当前验收路线。
     *
     * @param passed 是否满足预期
     * @param message 失败时指出异常现象的文本
     * @throws AssertionError 验收条件不成立
     */
    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    /**
     * 以双倍分辨率绘制窗口内容区并写入 PNG。
     *
     * @param type 要截取的窗口类型
     * @param name 不含扩展名的截图文件名
     * @throws Exception 等待窗口、绘制组件或写入图片失败
     */
    private static void shot(Class<?> type, String name) throws Exception {
        await(() -> window(type) != null && find(window(type),
                c -> c instanceof NightCampus canvas && !canvas.ready()) == null, "paint " + name);
        Thread.sleep(240);
        BufferedImage png = edt(() -> {
            Container content = ((RootPaneContainer) window(type)).getContentPane();
            BufferedImage image = new BufferedImage(2 * content.getWidth(), 2 * content.getHeight(),
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try {
                g.scale(2, 2);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                content.printAll(g);
            } finally {
                g.dispose();
            }
            return image;
        });
        if (!ImageIO.write(png, "PNG", out.resolve(name + ".png").toFile())) throw new AssertionError("PNG");
    }
}
