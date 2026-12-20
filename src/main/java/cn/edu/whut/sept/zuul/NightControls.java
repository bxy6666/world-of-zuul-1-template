package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;

/** 单人菜单、场景操作和对话框共用的夜间配色与控件。 */
final class NightControls {
    /** 面板底色。 */
    static final Color INK = new Color(0x101c2d);
    /** 暗处的次级操作。 */
    static final Color SLATE = new Color(0x243b54);
    /** 当前操作与已点亮的灯。 */
    static final Color GOLD = new Color(0xffcf80);
    /** 大段文字的前景色。 */
    static final Color TEXT = new Color(0xe7eff8);
    /** 次要说明。 */
    static final Color MUTED = new Color(0xaec4db);

    /** 工具类不创建实例。 */
    private NightControls() {
    }

    /**
     * 生成显示纯文本的标签。
     *
     * @param text 显示内容
     * @param size 字号
     * @param color 前景色
     * @return 文本控件
     */
    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setText(text);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    /**
     * 用相同的视觉反馈表示鼠标悬停、键盘焦点和按下。
     *
     * @param title 按钮文本
     * @param primary 是否为主操作
     * @param action 点击后的事件线程操作
     * @return 可用于网格或工具栏的按钮
     */
    static JButton button(String title, boolean primary, Runnable action) {
        JButton button = new JButton(title);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        emphasize(button, primary);
        button.setBorder(new EmptyBorder(6, 7, 6, 7));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getModel().addChangeListener(event -> tint(button));
        button.addFocusListener(new FocusAdapter() {
            /**
             * 按钮获得键盘焦点时按当前状态更新底色。
             *
             * @param event 按钮获得焦点的通知
             */
            @Override
            public void focusGained(FocusEvent event) {
                tint(button);
            }

            /**
             * 移除键盘焦点提示，同时保留鼠标悬停或按下时的反馈。
             *
             * @param event 按钮失去焦点的通知
             */
            @Override
            public void focusLost(FocusEvent event) {
                tint(button);
            }
        });
        button.addActionListener(event -> action.run());
        return button;
    }

    /**
     * 切换优先操作，不替换已经绑定的快捷键和监听器。
     *
     * @param button 需要更新的按钮
     * @param primary 是否应突出显示
     */
    static void emphasize(JButton button, boolean primary) {
        button.putClientProperty("primary", primary);
        button.setFont(new Font("Microsoft YaHei", primary ? Font.BOLD : Font.PLAIN, 15));
        button.setForeground(primary ? INK : TEXT);
        tint(button);
    }

    /**
     * 在控件获得键盘焦点、悬停或按下时更新色调。
     *
     * @param button 当前按钮
     */
    private static void tint(JButton button) {
        boolean primary = Boolean.TRUE.equals(button.getClientProperty("primary"));
        Color base = primary ? GOLD : SLATE;
        var model = button.getModel();
        if (!model.isEnabled() || model.isPressed()) {
            button.setBackground(base.darker());
        } else if (model.isRollover() || button.isFocusOwner()) {
            button.setBackground(primary ? new Color(0xffdfa8) : base.brighter());
        } else {
            button.setBackground(base);
        }
    }
}
