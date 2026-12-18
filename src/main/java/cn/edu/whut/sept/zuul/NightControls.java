package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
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
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", Boolean.TRUE);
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
        Color base = primary ? GOLD : SLATE;
        button.setFont(new Font("Microsoft YaHei", primary ? Font.BOLD : Font.PLAIN, 15));
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setForeground(primary ? INK : TEXT);
        button.setBackground(base);
        button.setBorder(new EmptyBorder(6, 7, 6, 7));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getModel().addChangeListener(event -> {
            var model = button.getModel();
            if (!model.isEnabled() || model.isPressed()) {
                button.setBackground(base.darker());
            } else if (model.isRollover() || button.isFocusOwner()) {
                button.setBackground(primary ? new Color(0xffdfa8) : base.brighter());
            } else {
                button.setBackground(base);
            }
        });
        button.addActionListener(event -> action.run());
        return button;
    }
}
