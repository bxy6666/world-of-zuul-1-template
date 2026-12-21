package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.button;
import static cn.edu.whut.sept.zuul.Story.Flag.*;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * 将当前地点可用的场景操作映射为命令，不在窗口中修改任务。
 *
 * <p>例如在酒吧点击刷卡时，只向统一入口发送 {@code unlock warehouse}。
 * 仅当 {@link GameSnapshot#flags()} 包含开门记录，界面才显示进入仓库的操作。
 * 因此缺少门禁卡、保存失败或读回早期进度时，门禁与引擎判定保持一致。</p>
 */
final class SceneActions extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 复用窗口的命令发送通道。 */
    private final transient Consumer<String> send;
    /** 同一地点的后续快照只在任务变化时重建按钮。 */
    private transient GameSnapshot previous;

    /**
     * 在底部操作栏中预留场景操作。
     *
     * @param send 接收英文命令的窗口回调
     */
    SceneActions(Consumer<String> send) {
        super(new GridLayout(1, 0, 6, 0));
        this.send = send;
        setOpaque(false);
        setPreferredSize(new Dimension(300, 40));
    }

    /**
     * Swing 容器不会把禁用状态自动传递给子按钮。断开连接后也要拦住快捷操作。
     *
     * @param active 窗口是否还接收命令
     */
    @Override
    public void setEnabled(boolean active) {
        super.setEnabled(active);
        for (Component control : getComponents()) {
            control.setEnabled(active);
        }
    }

    /**
     * 收到新状态后刷新。首次恢复供电与首次恢复系统是两个不同的节点。
     *
     * @param state 当前窗口对应的游戏快照
     */
    void refresh(GameSnapshot state) {
        if (state.finished()) {
            setEnabled(false);
            return;
        }
        GameSnapshot before = previous;
        previous = state;
        // 联机同伴移动时，反序列化可能产生内容相同的新对象。按值比较可保留键盘焦点。
        if (before != null && before.roomId().equals(state.roomId())
                && before.flags().equals(state.flags()) && Objects.equals(before.ending(), state.ending())
                && Objects.equals(before.inventory(), state.inventory())) {
            return;
        }
        removeAll();
        populate(state);
        if (getComponent(0) instanceof javax.swing.JButton button) {
            button.setToolTipText(button.getText() + "  ·  E");
        }
        if (!isEnabled()) {
            setEnabled(false);
        }
        revalidate();
        repaint();
        if (before != null && before.ending() == null && state.ending() != null
                && "control".equals(before.roomId()) && "control".equals(state.roomId())) {
            // 先完成地图和探索记录的本次刷新，再打开模态结算框。恢复通关档时不重复弹出。
            SwingUtilities.invokeLater(() -> {
                if (isShowing() && previous.ending() != null && isEnabled()) {
                    SceneDialogs.ending(this, state.ending());
                }
            });
        }
    }

    /** 键盘与鼠标共用当前场景的第一项操作，场景切换后不保留旧按钮。 */
    void activate() {
        if (isEnabled() && getComponentCount() > 0 && getComponent(0) instanceof javax.swing.JButton button) {
            button.doClick(0);
        }
    }

    /**
     * 构建一个或两个与当前场景相关的选择。
     *
     * @param state 引擎返回的任务标志与当前位置
     */
    private void populate(GameSnapshot state) {
        var done = state.flags();
        switch (state.roomId()) {
            case "lab" -> command("询问值班员", "talk");
            case "office" -> pickup(state, "门禁卡", "keycard");
            case "pub" -> {
                if (done.contains(OPENED)) {
                    command("进入地下仓库", "go south");
                } else {
                    command("刷卡开仓", "unlock warehouse");
                }
            }
            case "warehouse" -> pickup(state, "保险丝", "fuse");
            case "theater" -> pickup(state, "笔记", "notebook");
            case "library" -> command("核对馆藏", "talk");
            case "activity" -> pickup(state, "工具箱", "toolkit");
            case "power" -> {
                if (done.contains(POWERED)) {
                    command("查看下一步", "quest");
                } else {
                    command("维修配电柜", "repair");
                }
            }
            case "data" -> {
                if (done.contains(AUTHORIZED)) {
                    command("进入中央控制室", "go south");
                } else {
                    var keypad = button("输入密码", true, () -> SceneDialogs.keypad(this, send));
                    NightControls.command(keypad, "unlock …");
                    add(keypad);
                }
            }
            case "control" -> {
                if (state.ending() == null) {
                    command("恢复系统", "use console");
                } else {
                    add(button("通关结算", true, () -> SceneDialogs.ending(this, state.ending())));
                }
            }
            default -> command("查看当前目标", "quest");
        }
    }

    /**
     * 依据物品的已保存位置切换拾取、找回和使用，避免提示玩家重复拾取。
     *
     * @param state 引擎确认的物品清单
     * @param title 展示名
     * @param item 英文物品名
     */
    private void pickup(GameSnapshot state, String title, String item) {
        InventoryView inventory = state.inventory();
        if (inventory.ground().stream().anyMatch(value -> item.equals(value.name()))) {
            command("拾取" + title, "take " + item);
        } else if (inventory.misplaced().stream().anyMatch(value -> item.equals(value.name()))) {
            command("找回" + title, "recover " + item);
        } else if ("notebook".equals(item)
                && inventory.carried().stream().anyMatch(value -> item.equals(value.name()))) {
            command("阅读笔记", "use notebook");
        } else {
            command("查看下一步", "quest");
        }
    }

    /**
     * 以按钮触发一条现有命令。
     *
     * @param title 可见的动作
     * @param line 与控制台等效的命令
     */
    private void command(String title, String line) {
        var control = button(title, getComponentCount() == 0, () -> send.accept(line));
        NightControls.command(control, line);
        add(control);
    }
}
