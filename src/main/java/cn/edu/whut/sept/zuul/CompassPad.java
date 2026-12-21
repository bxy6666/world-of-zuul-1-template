package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.GOLD;
import static cn.edu.whut.sept.zuul.NightControls.MINT;
import static cn.edu.whut.sept.zuul.NightControls.MUTED;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** 在罗盘四周显示出口名称，缺少出口的方位只保留刻度。 */
final class CompassPad extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 地图方向、对应的按键与无障碍名称。 */
    private static final Map<String, String> HEADINGS = Map.of(
            "north", "北 ↑", "east", "东 →", "south", "南 ↓", "west", "← 西");
    /** 同一组按钮随快照更新，不重复安装监听器。 */
    private final Map<String, JButton> exits = new LinkedHashMap<>();

    /**
     * 通过主窗口的操作入口创建四个方向按钮。
     *
     * @param factory 接收显示文字与移动命令
     */
    CompassPad(BiFunction<String, String, JButton> factory) {
        super(null);
        setOpaque(false);
        HEADINGS.forEach((dir, title) -> {
            JButton button = factory.apply(title, "go " + dir);
            button.setFont(CampusWindow.font(14));
            button.setBorder(new EmptyBorder(4, 3, 4, 3));
            button.setVisible(false);
            exits.put(dir, button);
            add(button);
        });
    }

    /**
     * 未取得地名时仍可用方向操作。锁定的入口可以尝试，具体原因由引擎返回。
     *
     * @param view 当前位置的出口和门禁状态
     */
    void display(GameSnapshot view) {
        exits.forEach((dir, button) -> {
            String id = view.exits().getOrDefault(dir, "");
            String name = id.isEmpty() ? HEADINGS.get(dir) : CampusPanel.siteTitle(id);
            String warning = PuzzleCommands.boundary(view.flags(), id);
            String detail = id.equals("portal") ? "随机传送" : warning;
            boolean available = !view.finished() && view.directions().contains(dir);
            button.setVisible(available);
            button.setEnabled(available);
            button.setText(name);
            button.setForeground(warning.isEmpty() ? MINT : GOLD);
            String description = HEADINGS.get(dir) + "   " + name + " · go " + dir + (detail.isEmpty() ? "" : " · " + detail);
            button.setToolTipText(description);
            button.getAccessibleContext().setAccessibleName(description);
        });
        repaint();
    }

    /** 为最长的六字地名留出完整宽度，中间的罗盘随可用空间收缩。 */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int bw = Math.max(94, Math.min(129, (w - 86) / 2));
        int bh = 40;
        exits.get("north").setBounds((w - bw) / 2, 1, bw, bh);
        exits.get("south").setBounds((w - bw) / 2, h - bh - 1, bw, bh);
        exits.get("west").setBounds(0, (h - bh) / 2, bw, bh);
        exits.get("east").setBounds(w - bw, (h - bh) / 2, bw, bh);
    }

    /**
     * 地图北向固定，金色指针指北，四个方位在无出口时仍可辨认。
     *
     * @param graphics 罗盘画笔
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(getWidth() / 2, getHeight() / 2);
            int r = Math.min((getHeight() - 90) / 2, (getWidth() - 2 * exits.get("west").getWidth() - 8) / 2);
            r = Math.max(22, r);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x4e6681));
            g.drawOval(-r, -r, r * 2, r * 2);
            for (int i = 0; i < 32; i++) {
                g.setStroke(new BasicStroke(i % 4 == 0 ? 1.7f : 1f));
                g.drawLine(0, -r + 1, 0, -r + (i % 4 == 0 ? 6 : 3));
                g.rotate(Math.PI / 16);
            }
            int p = r - 7;
            g.setColor(GOLD);
            g.fillPolygon(new int[] {0, -7, 0, 7}, new int[] {-p, 6, 2, 6}, 4);
            g.setColor(MUTED);
            g.fillPolygon(new int[] {0, -5, 0, 5}, new int[] {p, 10, 7, 10}, 4);
            g.setFont(CampusWindow.font(11));
            g.drawString("西", -r + 4, 4);
            g.drawString("东", r - 15, 4);
            if (!exits.get("north").isVisible()) {
                g.setColor(GOLD);
                g.drawString("北", -6, -r - 8);
            }
            if (!exits.get("south").isVisible()) {
                g.setColor(MUTED);
                g.drawString("南", -6, r + 17);
            }
        } finally {
            g.dispose();
        }
    }
}
