package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** 夜间界面共用的颜色、文字、焦点描边与快捷键。 */
final class NightControls {
    /** 窗口底色。 */
    static final Color INK = new Color(0x10192e);
    /** 清单与按钮的底色。 */
    static final Color SLATE = new Color(0x243652);
    /** 当前操作与已点亮的灯。 */
    static final Color GOLD = new Color(0xffcf88);
    /** 正文文字。 */
    static final Color TEXT = new Color(0xf4f3ea);
    /** 次要说明。 */
    static final Color MUTED = new Color(0xb0c4dc);
    /** 位置与可达路线。 */
    static final Color MINT = new Color(0x8be3d3);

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
     * 绑定快捷键与现有按钮，键盘也遵守按钮的可用状态。
     *
     * @param root 当前窗口的内容区
     * @param key 按键码
     * @param target 对应操作
     */
    static void shortcut(JComponent root, int key, JButton target) {
        root.registerKeyboardAction(event -> target.doClick(0), KeyStroke.getKeyStroke(key, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * 关闭对话框时不执行破坏性操作。
     *
     * @param dialog 可用 Esc 取消的模态框
     */
    static void dismissible(JDialog dialog) {
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * 让按钮保留原生键盘、鼠标与辅助功能事件，只定制绘制方式。
     *
     * @param title 按钮文本
     * @param primary 是否为主操作
     * @param action 点击回调，可由调用方随后绑定
     * @return 可放入工具栏或操作区的按钮
     */
    static JButton button(String title, boolean primary, Runnable action) {
        JButton button = new JButton(title);
        button.setUI(new NightButtonUI());
        button.setRolloverEnabled(true);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(7, 9, 7, 9));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        emphasize(button, primary);
        if (action != null) {
            button.addActionListener(event -> action.run());
        }
        return button;
    }

    /**
     * 切换优先操作，不替换已经绑定的快捷键和监听器。
     *
     * @param button 需要更新的按钮
     * @param primary 是否应突出显示
     */
    static void emphasize(JButton button, boolean primary) {
        button.setFont(new Font("Microsoft YaHei", primary ? Font.BOLD : Font.PLAIN, 15));
        button.setForeground(primary ? INK : TEXT);
        button.setBackground(primary ? GOLD : SLATE);
    }

    /** 在高分屏上按矢量轮廓绘制按钮，禁用状态不用系统的浅色浮雕文字。 */
    private static final class NightButtonUI extends BasicButtonUI {
        /**
         * 先画底色与焦点环，图标及文本仍使用 Swing 自身的布局和裁切逻辑。
         *
         * @param graphics 当前按钮的画笔
         * @param component 当前按钮
         */
        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            var model = button.getModel();
            boolean primary = GOLD.equals(button.getBackground());
            int w = button.getWidth();
            int h = button.getHeight();
            Color base = button.getBackground();
            if (!model.isEnabled()) {
                base = new Color(0x19263b);
            } else if (model.isPressed() && model.isArmed()) {
                base = primary ? new Color(0xecad69) : new Color(0x17283f);
            } else if (model.isRollover()) {
                base = primary ? new Color(0xffde9e) : new Color(0x385579);
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(base);
                g.fillRoundRect(0, 0, w, h, 12, 12);
                boolean focus = button.isFocusOwner() && model.isEnabled();
                g.setColor(focus ? primary ? new Color(0x996230) : MINT : new Color(207, 225, 255, 28));
                g.setStroke(new BasicStroke(focus ? 1.6f : 1f));
                int margin = focus ? 3 : 1;
                g.drawRoundRect(margin, margin, w - 2 * margin - 1, h - 2 * margin - 1, 10, 10);
                super.paint(g, component);
            } finally {
                g.dispose();
            }
        }

        /**
         * 禁用时保留可读的单色字形，防止主题自行叠加阴影。
         *
         * @param graphics 绘图上下文
         * @param button 所属按钮
         * @param bounds Swing 计算的文字区
         * @param text 适应可用宽度后的标题
         */
        @Override
        protected void paintText(Graphics graphics, AbstractButton button, Rectangle bounds, String text) {
            graphics.setColor(button.isEnabled() ? button.getForeground() : new Color(0x8494ab));
            graphics.drawString(text, bounds.x, bounds.y + graphics.getFontMetrics().getAscent());
        }
    }
}
