package cn.edu.whut.sept.zuul;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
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
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

/** 通过 Swing 的真实按钮、输入框和双列清单操作本地会话。截图只绘制组件内容。 */
public final class SoloProbe {
    private static final String NAME = "小林";
    private static Path out;
    private static Field viewField;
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

    /** 目录不能当数据库；移开临时目录后可原地重试，失败状态不允许覆盖存档。 */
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

    /** 从新游戏走到首次通关，中途执行一次自动续玩和一次手动回档。 */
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
        action("东 →", "office");
        action("拾取门禁卡", "office");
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
        for (String key : List.of("3", "1", "4", "2")) click(JDialog.class, key);
        shot(JDialog.class, "04-keypad");
        click(JDialog.class, "确认");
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
        close(CampusWindow.class);
    }

    /** 在阶梯教室同时具备地面的笔记和背包中的门禁卡。验证切换列和清除选择时的按钮状态。 */
    private static void inventorySelection() throws Exception {
        click(CampusWindow.class, "背包");
        await(() -> window(InventoryDialog.class) != null, "open inventory");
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

    private static JList<?> itemList(Window root, String name) {
        return (JList<?>) find(root, c -> c instanceof JList<?> && name.equals(c.getName()) && c.isShowing());
    }

    /** 随机生成的饼干可能改变列表顺序，按物品标识定位。 */
    private static void selectItem(JList<?> list, String name) {
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (list.getModel().getElementAt(i) instanceof Item item && name.equals(item.name())) {
                list.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("Missing item " + name);
    }

    private static void checkNoSelection(Window root) {
        JButton pickup = button(InventoryDialog.class, "拾取");
        JButton use = button(InventoryDialog.class, "使用");
        check(pickup != null && !pickup.isEnabled() && use != null && !use.isEnabled(),
                "Transfer and use must be disabled after clearing a selection");
        check(find(root, c -> c instanceof JLabel label && "选择物品查看详情".equals(label.getText())
                && label.isShowing()) != null, "Stale item details");
    }

    /** 中文全角空格与英文大写参数也应触发确认。取消后再请求一帧，核对引擎实际保留的背包。 */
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

    private static JTextField commandField() {
        return (JTextField) find(window(CampusWindow.class), c -> c instanceof JTextField && c.isShowing());
    }

    /** 在通关后切换字号，下一次从菜单开新游戏时仍应保留设置。 */
    private static void setLargeFont(GameSnapshot before) throws Exception {
        click(CampusWindow.class, "存档");
        click(SaveDialog.class, "18");
        GameSnapshot changed = next(before, "control");
        check(changed.saves().fontSize() == 18, "Font size not saved");
        sameProgress(before, changed, "Font change");
        click(SaveDialog.class, "返回地图");
        await(() -> window(SaveDialog.class) == null, "return after font change");
    }

    /** 缩到窗口允许的最小尺寸，核对持久化字号、中文开场提示，再实际提交任务查询。 */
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

    /** 把应用自身的窗口内容区设为固定的逻辑尺寸，截取包含反馈区的大地图。 */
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

    /** 在真正的存档对话框里按组件名操作第一个槽位，等到引擎回执送达。 */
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

    private static JButton byName(String name) {
        Window root = window(SaveDialog.class);
        return root == null ? null : (JButton) find(root,
                c -> c instanceof JButton button && name.equals(button.getName()) && button.isShowing());
    }

    private static void sameProgress(GameSnapshot expected, GameSnapshot actual, String step) {
        check(expected.player().equals(actual.player()) && expected.roomId().equals(actual.roomId())
                && expected.flags().equals(actual.flags()) && expected.visited().equals(actual.visited())
                && expected.history().equals(actual.history()) && expected.inventory().equals(actual.inventory())
                && java.util.Objects.equals(expected.ending(), actual.ending()), step + " changed progress");
    }

    private static void menu(boolean saved) throws Exception {
        Main.main(new String[] {"--solo", NAME, file.toString()});
        await(() -> button(SoloMenu.class, "新游戏") != null && button(SoloMenu.class, "新游戏").isEnabled(),
                "new game enabled");
        check(edt(() -> button(SoloMenu.class, "继续游戏").isEnabled()) == saved, "Continue state");
    }

    private static void close(Class<?> type) throws Exception {
        edt(() -> {window(type).dispose(); return null;});
        await(() -> window(type) == null, "close " + type.getName());
    }

    private static GameSnapshot action(String label, String expected) throws Exception {
        GameSnapshot before = edt(SoloProbe::view);
        click(CampusWindow.class, label);
        return next(before, expected);
    }

    private static GameSnapshot next(GameSnapshot before, String expected) throws Exception {
        await(() -> view() != null && view() != before, "arrived at " + expected);
        GameSnapshot after = edt(SoloProbe::view);
        check(after.roomId().equals(expected) && !after.finished() && !after.message().startsWith("Save failed"),
                "Expected " + expected + ", received " + after);
        System.out.println("[" + after.roomId() + "] " + after.message());
        return after;
    }

    private static GameSnapshot view() throws Exception {
        Window game = window(CampusWindow.class);
        return game == null ? null : (GameSnapshot) viewField.get(find(game, CampusPanel.class::isInstance));
    }

    private static void click(Class<?> type, String title) throws Exception {
        await(() -> button(type, title) != null && button(type, title).isEnabled(), "button " + title);
        SwingUtilities.invokeLater(() -> button(type, title).doClick(0));
    }

    private static JButton button(Class<?> type, String title) {
        Window root = window(type);
        return root == null ? null : (JButton) find(root,
            c -> c instanceof JButton button && title.equals(button.getText()) && button.isShowing());
    }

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

    private static Window window(Class<?> type) {
        for (Window w : Window.getWindows()) if (type.isInstance(w) && w.isShowing()) return w;
        return null;
    }

    private static void await(Callable<Boolean> condition, String title) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (edt(condition)) return;
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out awaiting " + title);
    }

    /** 在 Swing 事件线程读写组件，等待超时视为窗口无响应。 */
    private static <T> T edt(Callable<T> call) throws Exception {
        FutureTask<T> task = new FutureTask<>(call);
        SwingUtilities.invokeLater(task);
        return task.get(12, TimeUnit.SECONDS);
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    /** 直接绘制真实窗口的内容区，双倍尺寸输出，无外加图题。 */
    private static void shot(Class<?> type, String name) throws Exception {
        await(() -> window(type) != null, "window " + name);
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
