package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 地图与房间近景共用的双视图舞台，按可用高度给罗盘、记录及输入框留出空间。 */
final class CampusStage extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 可直接前往相邻地标的校园地图。 */
    private final CampusPanel map;
    /** 随地点切换的房间插画。 */
    private final RoomScene room = new RoomScene();
    /** 小图上的透明切换按钮，防止放大地图时误走一步。 */
    private final JButton swap = new PreviewButton();
    /** 方向和目标地点。 */
    private final CompassPad compass;
    /** 记录与命令行。 */
    private final JPanel journal;
    /** 默认把地图铺在大画面。 */
    private boolean closeUp;

    /**
     * 同一组组件通过改变边界交换位置，保留滚动和键盘焦点。
     *
     * @param map 交互地图
     * @param compass 罗盘
     * @param journal 记录与命令输入区
     */
    CampusStage(CampusPanel map, CompassPad compass, JPanel journal) {
        super(null);
        this.map = map;
        this.compass = compass;
        this.journal = journal;
        setBackground(NightControls.INK);
        add(swap);
        add(map);
        add(room);
        add(compass);
        add(journal);
        swap.addActionListener(event -> swap());
        swap.setText("放大近景");
        swap.setToolTipText("放大近景  ·  M");
    }

    /** 在地图与场景之间切换，不生成命令或改变足迹。 */
    void swap() {
        closeUp = !closeUp;
        swap.setText(closeUp ? "放大地图" : "放大近景");
        swap.setToolTipText(swap.getText() + "  ·  M");
        revalidate();
        repaint();
    }

    /**
     * 更新确认后的两个画面。
     *
     * @param view 当前游戏快照
     */
    void display(GameSnapshot view) {
        map.display(view);
        room.display(view);
        compass.display(view);
    }

    /**
     * 同步控制地图的引导光点和近景的环境动效。
     *
     * @param enabled 是否显示动态效果
     */
    void motion(boolean enabled) {
        map.motion(enabled);
        room.animate(enabled);
    }

    /** 透明按钮覆盖小图，重绘图像时需要一并重绘取景符号。 */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    /** 地图宽度优先匹配其宽高比，窄屏下先保证操作区和至少两行反馈。 */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int side = Math.max(286, Math.min(Math.min(442, w * 38 / 100), w - h * 1000 / 850));
        int left = w - side;
        int gap = side < 315 ? 9 : 13;
        int inner = side - gap * 2;
        int pad = Math.max(138, Math.min(h / 4, 166));
        int preview = Math.min(h - pad - 170, Math.min((int) (inner * .82), h * 43 / 100));
        preview = Math.max(98, preview);
        int top = preview + 8;
        var main = closeUp ? room : map;
        var small = closeUp ? map : room;
        main.setBounds(0, 0, left, h);
        small.setBounds(left + gap, 0, inner, preview);
        swap.setBounds(small.getBounds());
        compass.setBounds(left + gap, top, inner, pad);
        journal.setBounds(left + gap, top + pad + 7, inner, Math.max(0, h - top - pad - 7));
    }

    /** 只在小图角落绘制放大标记，整个小图均可点击。 */
    private static final class PreviewButton extends JButton {
        /** Swing 序列化标识。 */
        private static final long serialVersionUID = 1L;

        /** 保留按钮的无障碍文字和空格激活行为。 */
        PreviewButton() {
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        /**
         * 画出四角取景符号和悬停边框。
         *
         * @param graphics 按钮画笔
         */
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int x = getWidth() - 36;
                boolean active = getModel().isRollover() || isFocusOwner();
                g.setColor(new Color(5, 18, 35, 187));
                g.fillRoundRect(x, 7, 29, 29, 10, 10);
                g.setColor(active ? NightControls.GOLD : NightControls.TEXT);
                g.setStroke(new java.awt.BasicStroke(1.6f));
                if (active) {
                    g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                }
                for (int k : new int[] {-1, 1}) {
                    for (int j : new int[] {-1, 1}) {
                        int u = x + 14 + 7 * k;
                        int v = 21 + 7 * j;
                        g.drawLine(u, v, u - k * 5, v);
                        g.drawLine(u, v, u, v - j * 5);
                    }
                }
            } finally {
                g.dispose();
            }
        }
    }
}
