package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.JPanel;

/** 开始画面的校园天际线。月色照亮钟楼，楼群的倒影落在湖面。 */
final class NightCampus extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 钟楼与教学楼的背光面。 */
    private static final Color SHADE = new Color(0x0c1b30);

    /** 面板延展至整个窗口。 */
    NightCampus() {
        setBackground(SHADE);
    }

    /**
     * 按窗口比例铺满夜景，重绘时用固定种子保持星空和灯光位置一致。
     *
     * @param graphics Swing 提供的开始画面绘图上下文
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.max(getWidth() / 1000.0, getHeight() / 620.0);
            g.translate((getWidth() - 1000 * scale) * .72, (getHeight() - 620 * scale) * .58);
            g.scale(scale, scale);
            Random stars = new Random(3142);
            sky(g, stars);
            skyline(g, stars);
            lake(g, stars);
            g.setPaint(new GradientPaint(0, 0, new Color(6, 16, 33, 251),
                    630, 0, new Color(6, 16, 33, 0)));
            g.fillRect(0, 0, 1000, 620);
        } finally {
            g.dispose();
        }
    }

    /**
     * 绘制满月、星空和远山。
     *
     * @param g 按设计尺寸缩放后的画笔
     * @param random 固定种子的夜空采样
     */
    private void sky(Graphics2D g, Random random) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x061630), 0, 436, new Color(0x6193ad)));
        g.fillRect(0, 0, 1000, 450);
        for (int i = 0; i < 370; i++) {
            g.setColor(new Color(210, 236, 255, random.nextInt(185) + 40));
            int size = 1 + random.nextInt(2);
            g.fillOval(random.nextInt(1000), random.nextInt(330), size, size);
        }
        g.setPaint(new RadialGradientPaint(836, 125, 144, new float[] {0, .45f, 1},
                new Color[] {new Color(250, 237, 203, 126), new Color(147, 208, 244, 52),
                             new Color(147, 208, 244, 0)}));
        g.fillOval(692, -19, 288, 288);
        g.setColor(new Color(0xffeac2));
        g.fillOval(797, 86, 78, 78);
        for (int layer = 0; layer < 3; layer++) {
            g.setColor(new Color(new int[] {0x406184, 0x2a4969, 0x183451}[layer]));
            int h = 300 + layer * 49;
            int previous = h;
            for (int x = 0; x <= 1020; x += 24) {
                int y = h + (int) (Math.sin(x * .016 + layer * 3) * 30) - random.nextInt(15);
                g.fillPolygon(new int[] {x - 24, x, x, x - 24}, new int[] {previous, y, 451, 451}, 4);
                previous = y;
            }
        }
    }

    /**
     * 绘制钟楼、教学楼和岸边林木。
     *
     * @param g 画笔
     * @param random 窗户与树木分布
     */
    private void skyline(Graphics2D g, Random random) {
        g.setColor(SHADE);
        for (int x = 315; x < 1000; x += 78) {
            int roof = 347 + random.nextInt(45);
            g.fillRect(x, roof, 80, 450 - roof);
            g.fillRect(x - 3, roof - 4, 86, 5);
            for (int y = roof + 10; y < 430; y += 21) {
                for (int j = 0; j < 4; j++) {
                    g.setColor(random.nextInt(13) == 0 ? NightControls.GOLD : new Color(0x1e3955));
                    g.fillRect(x + 8 + j * 17, y, 8, 13);
                }
            }
            g.setColor(SHADE);
        }
        g.fillRect(641, 238, 86, 205);
        g.fillRect(634, 230, 100, 12);
        g.fillPolygon(new int[] {637, 684, 731}, new int[] {232, 171, 232}, 3);
        g.fillRect(683, 146, 2, 52);
        g.setColor(new Color(0x24405b));
        g.fillRect(713, 242, 14, 160);
        g.fillRect(644, 315, 67, 4);
        for (int i = 0; i < 4; i++) {
            g.fillRoundRect(651 + i * 14, 330, 8, 52, 8, 8);
        }
        g.setColor(NightControls.GOLD);
        g.fillOval(681, 141, 6, 6);
        g.fillOval(656, 255, 44, 44);
        g.setColor(SHADE);
        g.fillOval(676, 275, 5, 5);
        g.drawLine(678, 277, 665, 268);
        g.drawLine(678, 277, 682, 262);
        g.setColor(new Color(0x061324));
        for (int x = 0; x <= 1000; x += 8) {
            int y = 353 + random.nextInt(66);
            g.fillPolygon(new int[] {x - 14, x, x + 14}, new int[] {444, y, 444}, 3);
        }
        g.fillRect(0, 436, 1000, 14);
    }

    /**
     * 用水平笔触表达湖面的月光和灯影。
     *
     * @param g 画笔
     * @param random 波纹位置
     */
    private void lake(Graphics2D g, Random random) {
        g.setPaint(new GradientPaint(0, 450, new Color(0x1c3d56), 0, 620, new Color(0x071324)));
        g.fillRect(0, 450, 1000, 170);
        for (int i = 0; i < 1250; i++) {
            int x = random.nextInt(1000);
            int y = random.nextInt(170);
            boolean moon = Math.abs(x - 824) < 12 + y / 5;
            g.setColor(moon ? new Color(255, 225, 169, 75) : new Color(110, 179, 216, 24));
            g.fillRect(x, 450 + y, 3 + random.nextInt(31), 1 + random.nextInt(2));
        }
    }
}
