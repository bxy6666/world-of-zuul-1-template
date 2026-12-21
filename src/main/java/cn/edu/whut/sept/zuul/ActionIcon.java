package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * 工具栏线描图标，避免不同系统的符号字体导致缺字。
 *
 * @param command 对应的按钮命令
 */
record ActionIcon(String command) implements Icon {
    /** @return 图标逻辑宽度 */
    @Override
    public int getIconWidth() {
        return 24;
    }

    /** @return 图标逻辑高度 */
    @Override
    public int getIconHeight() {
        return 24;
    }

    /**
     * 在统一的二十四单位坐标内画出操作轮廓。
     *
     * @param owner 当前按钮
     * @param graphics 图标画笔
     * @param x 左边缘
     * @param y 上边缘
     */
    @Override
    public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(owner.isEnabled() ? NightControls.GOLD : NightControls.MUTED);
            switch (command) {
                case "look" -> {
                    g.drawOval(3, 3, 13, 13);
                    g.drawLine(14, 14, 21, 21);
                    g.drawArc(6, 6, 7, 7, 90, 84);
                }
                case "back" -> {
                    g.drawArc(6, 7, 15, 13, 270, 180);
                    g.drawLine(3, 7, 14, 7);
                    g.drawLine(3, 7, 8, 2);
                    g.drawLine(3, 7, 8, 12);
                    g.drawLine(9, 20, 14, 20);
                }
                case "items" -> {
                    g.drawRoundRect(4, 5, 16, 16, 8, 8);
                    g.drawRoundRect(7, 13, 10, 6, 2, 2);
                    g.drawArc(9, 1, 6, 8, 0, 180);
                    g.drawLine(9, 9, 15, 9);
                }
                case "quest" -> {
                    g.drawLine(5, 3, 5, 22);
                    g.drawPolygon(new int[] {5, 19, 15, 19, 5}, new int[] {4, 4, 9, 14, 14}, 5);
                }
                case "talk" -> {
                    g.drawPolygon(new int[] {3, 21, 21, 12, 6, 6, 3}, new int[] {4, 4, 16, 16, 21, 16, 16}, 7);
                    for (int k = 7; k < 18; k += 5) {
                        g.fillOval(k - 1, 9, 2, 2);
                    }
                }
                case "hint" -> {
                    g.drawArc(5, 2, 14, 14, -46, 272);
                    g.drawLine(7, 14, 9, 17);
                    g.drawLine(17, 14, 15, 17);
                    g.drawLine(9, 18, 15, 18);
                    g.drawLine(10, 21, 14, 21);
                }
                case "map" -> {
                    g.drawPolygon(new int[] {2, 9, 15, 22, 22, 15, 9, 2},
                            new int[] {6, 3, 6, 3, 18, 21, 18, 21}, 8);
                    g.drawLine(9, 3, 9, 18);
                    g.drawLine(15, 6, 15, 21);
                }
                case "save" -> {
                    g.drawPolygon(new int[] {4, 16, 21, 21, 4}, new int[] {3, 3, 8, 21, 21}, 5);
                    g.drawRect(8, 3, 7, 6);
                    g.drawRect(8, 14, 9, 7);
                }
                case "stats" -> {
                    g.drawArc(6, 2, 12, 14, 180, 180);
                    g.drawLine(6, 9, 6, 3);
                    g.drawLine(18, 9, 18, 3);
                    g.drawLine(3, 3, 21, 3);
                    g.drawArc(2, 3, 8, 8, 90, 180);
                    g.drawArc(14, 3, 8, 8, 270, 180);
                    g.drawLine(12, 16, 12, 20);
                    g.drawLine(8, 21, 16, 21);
                }
                default -> g.drawOval(4, 4, 16, 16);
            }
        } finally {
            g.dispose();
        }
    }
}
