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

/** 根据已提交的快照选择下一步操作，地点和道具的实际校验由命令处理器负责。 */
final class SceneActions extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 复用窗口的命令发送通道。 */
    private final transient Consumer<String> send;
    /** 同一地点的后续快照只在任务变化时重建按钮。 */
    private transient GameSnapshot previous;

    /**
     * 在侧栏中预留一行场景操作。
     *
     * @param send 接收英文命令的窗口回调
     */
    SceneActions(Consumer<String> send) {
        super(new GridLayout(1, 0, 6, 0));
        this.send = send;
        setOpaque(false);
        setPreferredSize(new Dimension(300, 40));
    }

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
        if (before != null && before.roomId().equals(state.roomId())
                && before.flags().equals(state.flags()) && Objects.equals(before.ending(), state.ending())) {
            return;
        }
        removeAll();
        populate(state);
        revalidate();
        repaint();
        if (before != null && before.ending() == null && state.ending() != null
                && "control".equals(before.roomId()) && "control".equals(state.roomId())) {
            SwingUtilities.invokeLater(() -> {
                if (isShowing() && previous.ending() != null && isEnabled()) {
                    SceneDialogs.ending(this, state.ending());
                }
            });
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
            case "office" -> command("拾取门禁卡", "take keycard");
            case "pub" -> {
                if (done.contains(OPENED)) {
                    command("进入地下仓库", "go south");
                } else {
                    command("刷卡开仓", "unlock warehouse");
                }
            }
            case "warehouse" -> command("拾取保险丝", "take fuse");
            case "theater" -> {
                command("拾取笔记", "take notebook");
                command("阅读笔记", "use notebook");
            }
            case "library" -> command("核对馆藏", "talk");
            case "activity" -> command("拾取工具箱", "take toolkit");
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
                    add(button("输入密码", true, () -> SceneDialogs.keypad(this, send)));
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
     * 以按钮触发一条现有命令。
     *
     * @param title 可见的动作
     * @param line 与控制台等效的命令
     */
    private void command(String title, String line) {
        add(button(title, getComponentCount() == 0, () -> send.accept(line)));
    }
}
