package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.*;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** 校园终端的数字输入与通关结果。 */
final class SceneDialogs {
    /** 仅通过静态入口打开。 */
    private SceneDialogs() {
    }

    /**
     * 让已存在自动进度的玩家确认重新开始。
     *
     * @param source 当前菜单中的控件
     * @return 仅明确点击确认时返回 true
     */
    static boolean confirmReset(JComponent source) {
        return confirm(SwingUtilities.getWindowAncestor(source), "校园迷踪 · 新游戏",
                "从校园正门重新开始？", "当前自动存档将被覆盖，手动存档会保留。", "确认新游戏");
    }

    /**
     * 覆盖进度或放下背包前先说明后果，回车和 Esc 默认取消。
     *
     * @param owner 操作所在的实际窗口
     * @param title 窗口标题
     * @param question 待确认的动作
     * @param detail 对进度或物品的影响
     * @param accept 确认按钮上的动词
     * @return 玩家是否明确接受
     */
    static boolean confirm(Window owner, String title, String question, String detail, String accept) {
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel sheet = new JPanel(new BorderLayout(0, 16));
        sheet.setBackground(INK);
        sheet.setBorder(new EmptyBorder(26, 28, 26, 28));
        sheet.add(label(question, 22, TEXT), BorderLayout.NORTH);
        sheet.add(label(detail, 16, MUTED), BorderLayout.CENTER);
        JPanel choices = new JPanel(new GridLayout(1, 2, 6, 0));
        choices.setPreferredSize(new Dimension(320, 42));
        choices.setOpaque(false);
        JButton cancel = button("取消", false, dialog::dispose);
        choices.add(cancel);
        dialog.getRootPane().setDefaultButton(cancel);
        // 只有确认按钮能写入标记。关闭标题栏或取消都保持旧档不变。
        JButton confirm = button(accept, true, () -> {
            dialog.getRootPane().putClientProperty("confirmed", Boolean.TRUE);
            dialog.dispose();
        });
        choices.add(confirm);
        sheet.add(choices, BorderLayout.SOUTH);
        present(dialog, sheet);
        return Boolean.TRUE.equals(dialog.getRootPane().getClientProperty("confirmed"));
    }

    /**
     * 打开四位数字键盘。密码正确与否由引擎判断。
     *
     * @param source 关联窗口中的场景面板
     * @param send 四位数字齐全才会发送的命令
     */
    static void keypad(JComponent source, Consumer<String> send) {
        JDialog dialog = modal(source, "数据中心 · 终端解锁");
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setBackground(INK);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));
        JLabel digits = label("—   —   —   —", 27, GOLD);
        digits.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(digits, BorderLayout.NORTH);
        // 用字符保留前导零，四位数字交由命令处理器核对，界面不内置正确密码。
        StringBuilder code = new StringBuilder(4);
        JButton confirm = button("确认", true, () -> {
            dialog.dispose();
            // 对话框打开期间联机窗口仍可能断开，此时不再发送命令。
            if (source.isEnabled()) {
                send.accept("unlock " + code);
            }
        });
        confirm.setEnabled(false);
        JPanel pad = new JPanel(new GridLayout(4, 3, 6, 6));
        pad.setPreferredSize(new Dimension(288, 202));
        pad.setOpaque(false);
        for (String key : new String[] {"1", "2", "3", "4", "5", "6", "7", "8", "9", "清空", "0", "退格"}) {
            JButton entry = button(key, false, () -> {
                switch (key) {
                    case "清空" -> code.setLength(0);
                    case "退格" -> code.setLength(Math.max(0, code.length() - 1));
                    default -> {
                        if (code.length() < 4) {
                            code.append(key);
                        }
                    }
                }
                digits.setText(String.join("   ", (code + "—".repeat(4 - code.length())).split("")));
                confirm.setEnabled(code.length() == 4);
            });
            pad.add(entry);
            if (key.length() == 1) {
                int digit = key.charAt(0) - '0';
                shortcut(panel, KeyEvent.VK_0 + digit, entry);
                shortcut(panel, KeyEvent.VK_NUMPAD0 + digit, entry);
            } else {
                shortcut(panel, key.equals("退格") ? KeyEvent.VK_BACK_SPACE : KeyEvent.VK_DELETE, entry);
            }
        }
        dialog.getRootPane().setDefaultButton(confirm);
        panel.add(pad, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
        actions.setPreferredSize(new Dimension(288, 40));
        actions.setOpaque(false);
        actions.add(button("取消", false, dialog::dispose));
        actions.add(confirm);
        panel.add(actions, BorderLayout.SOUTH);
        present(dialog, panel);
    }

    /**
     * 展示首次通关时已经存档的成绩和成就。
     *
     * @param source 关联的场景面板
     * @param score 引擎结算，不在界面重新计算
     */
    static void ending(JComponent source, Score score) {
        JDialog dialog = modal(source, "校园迷踪 · 通关结算");
        JPanel sheet = new JPanel(new GridLayout(0, 1, 0, 8));
        sheet.setBackground(INK);
        sheet.setBorder(new EmptyBorder(26, 32, 26, 32));
        sheet.add(label("停电之夜   /   首次通关", 14, GOLD));
        sheet.add(label("校园的灯一排排亮了起来。", 24, TEXT));
        for (String line : score.summary().split("\\n")) {
            sheet.add(label(line, 16, MUTED));
        }
        sheet.add(button("继续探索", true, dialog::dispose));
        present(dialog, sheet);
    }

    /**
     * 模态窗口只关联发出命令的玩家窗口。
     *
     * @param source 打开对话框的控件
     * @param title 标题栏文字
     * @return 关闭时释放资源的对话框
     */
    private static JDialog modal(JComponent source, String title) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(source),
                title, Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        return dialog;
    }

    /**
     * 依据中文内容尺寸居中显示。
     *
     * @param dialog 待显示的弹窗
     * @param panel 其完整内容
     */
    private static void present(JDialog dialog, JPanel panel) {
        dismissible(dialog);
        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(dialog.getOwner());
        dialog.setVisible(true);
    }
}
