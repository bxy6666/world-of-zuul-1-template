package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 用 Java2D 绘制校园夜景。静态地形与建筑按画布尺寸缓存，玩家标记随快照单独更新。
 * 道路连接五个常驻场景与酒吧北侧的传送入口。进入传送室后直接显示服务端确认的落点。
 */
final class CampusPanel extends JPanel {
    /** Swing 组件序列化版本。 */
    private static final long serialVersionUID = 1L;
    /** 校园地图的设计宽度。 */
    private static final int WIDTH = 800;
    /** 校园地图的设计高度。 */
    private static final int HEIGHT = 660;
    /** 暖色标记表示当前玩家。 */
    private static final Color SELF = new Color(0xffcf80);
    /** 青色标记表示在线同伴。 */
    private static final Color PEER = new Color(0x83ebd7);
    /** 场景文字的深色衬底。 */
    private static final Color INK = new Color(0x091827);

    /**
     * 建筑落位及中文地名。
     *
     * @param id 服务端场景标识
     * @param title 中文地名
     * @param x 门口横坐标
     * @param y 门口纵坐标
     */
    private record Site(String id, String title, int x, int y) { }

    /** 常驻场景的布局。玩家不会在传送入口停留，因此入口单独绘制。 */
    private static final List<Site> SITES = List.of(
            new Site("pub", "校园酒吧", 132, 304),
            new Site("outside", "校园正门", 400, 304),
            new Site("theater", "阶梯教室", 668, 304),
            new Site("lab", "计算机实验室", 400, 522),
            new Site("office", "管理办公室", 668, 522));
    /** 当前场景与玩家位置。 */
    private transient GameSnapshot state;
    /** 已绘制的静态校园夜景。 */
    private transient BufferedImage landscape;
    /** 最近一次到达新场景的时间，用于短暂强调本人的位置。 */
    private transient long arrivedAt;
    /** 仅在位置变化后的半秒内重绘动态标记。 */
    private final Timer arrival = new Timer(25, event -> {
        if (!isShowing() || elapsed() >= 1) {
            ((Timer) event.getSource()).stop();
        }
        repaint();
    });

    /** 注册地图悬浮说明，以便查看同一地点的完整玩家名单。 */
    CampusPanel() {
        setBackground(INK);
        setToolTipText("校园地图");
    }

    /**
     * 更新各场景内的玩家标识。
     *
     * @param snapshot 服务端同步的当前位置
     */
    void display(GameSnapshot snapshot) {
        if (state == null || !snapshot.roomId().equals(state.roomId())) {
            arrivedAt = System.nanoTime();
            arrival.restart();
        }
        state = snapshot;
        repaint();
    }

    /**
     * 返回本次到达动画的归一化进度。
     *
     * @return 介于零和一之间的进度
     */
    private double elapsed() {
        return Math.min(1.0, (System.nanoTime() - arrivedAt) / 500_000_000.0);
    }

    /**
     * 保持地图的长宽比，窗口缩小时不裁切任一建筑。
     *
     * @return 设计坐标转换到组件坐标的比例
     */
    private double scale() {
        return Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
    }

    /**
     * 返回同一地点所有同伴的名字，按名称稳定排序。
     *
     * @param site 待查询场景
     * @return 以顿号分隔的同伴名称
     */
    private String companions(Site site) {
        if (state == null) {
            return "";
        }
        return state.positions().entrySet().stream()
                .filter(entry -> site.id().equals(entry.getValue()))
                .map(Map.Entry::getKey)
                .filter(name -> !name.equals(state.player()))
                .sorted().collect(Collectors.joining("、"));
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        double factor = scale();
        double x = (event.getX() - getWidth() / 2.0) / factor + WIDTH / 2.0;
        double y = (event.getY() - getHeight() / 2.0) / factor + HEIGHT / 2.0;
        if (x >= 80 && x <= 335 && y >= 111 && y <= 198) {
            return "传送室 · 从校园酒吧向北，进入后随机抵达其他场景";
        }
        for (Site site : SITES) {
            if (Math.abs(x - site.x()) < 108 && y > site.y() - 110 && y < site.y() + 84) {
                String peers = companions(site);
                String here = state != null && site.id().equals(state.roomId()) ? " · 我在此处" : "";
                return site.title() + here + (peers.isEmpty() ? "" : " · 同伴 " + peers);
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        double factor = scale();
        if (factor <= 0) {
            return;
        }
        if (landscape == null || landscape.getWidth() != getWidth() || landscape.getHeight() != getHeight()) {
            landscape = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D background = landscape.createGraphics();
            try {
                prepare(background, factor);
                drawLandscape(background, factor);
            } finally {
                background.dispose();
            }
        }
        graphics.drawImage(landscape, 0, 0, null);
        Graphics2D overlay = (Graphics2D) graphics.create();
        try {
            prepare(overlay, factor);
            for (Site site : SITES) {
                mark(overlay, site, factor);
            }
        } finally {
            overlay.dispose();
        }
    }

    /**
     * 将画笔原点定位到居中的设计画布。
     *
     * @param g 画笔
     * @param factor 组件缩放比例
     */
    private void prepare(Graphics2D g, double factor) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.translate((getWidth() - WIDTH * factor) / 2, (getHeight() - HEIGHT * factor) / 2);
        g.scale(factor, factor);
    }

    /**
     * 绘制包含星空、山脊、校园道路以及建筑的静态背景。
     *
     * @param g 地图画笔
     * @param factor 缩放比例
     */
    private void drawLandscape(Graphics2D g, double factor) {
        int edge = (int) (getWidth() / factor) + 1;
        int height = (int) (getHeight() / factor) + 1;
        g.setPaint(new GradientPaint(0, 0, new Color(0x0b1c37), 0, 174, new Color(0x557493)));
        g.fillRect(-edge, -height, edge * 3, height * 2);
        Random random = new Random(730);
        for (int i = 0; i < 170; i++) {
            g.setColor(new Color(228, 241, 255, 65 + random.nextInt(170)));
            int size = 1 + random.nextInt(2);
            g.fillOval(random.nextInt(1200) - 200, random.nextInt(250) - 110, size, size);
        }
        glow(g, 661, 77, 105, new Color(0xbedcfb), 105);
        g.setColor(new Color(0xffedc7));
        g.fillOval(635, 51, 52, 52);
        g.setColor(new Color(0x325575));
        g.fillOval(648, 43, 47, 47);
        for (int layer = 0; layer < 3; layer++) {
            Polygon ridge = new Polygon();
            ridge.addPoint(-edge, 215);
            for (int x = -edge; x <= edge * 2 + 40; x += 37) {
                int y = 134 + layer * 15 + (int) (Math.sin(x * 0.02 + layer) * 13);
                ridge.addPoint(x, y - random.nextInt(21));
            }
            ridge.addPoint(edge * 2, 215);
            g.setColor(new Color(new int[] {0x334e6b, 0x213b56, 0x122c40}[layer]));
            g.fillPolygon(ridge);
        }
        g.setPaint(new GradientPaint(0, 162, new Color(0x143348), 0, 640, new Color(0x081b2b)));
        g.fillRect(-edge, 170, edge * 3, height * 2);
        for (int i = 0; i < 1600; i++) {
            int x = random.nextInt(1400) - 300;
            int y = random.nextInt(680) + 180;
            g.setColor(new Color(100, 171, 158, random.nextInt(55)));
            g.drawLine(x, y, x + random.nextInt(5) + 1, y - 1);
        }
        for (int x = -100; x <= 900; x += 14) {
            pine(g, x, 184 + random.nextInt(24), 23 + random.nextInt(42));
        }
        drawPond(g, random);
        for (int[] grove : new int[][] {{1, 264}, {238, 262}, {521, 245}, {765, 260},
                {22, 441}, {256, 456}, {499, 434}, {753, 456}, {237, 594}, {511, 573}, {774, 584}}) {
            for (int i = 0; i < 7; i++) {
                pine(g, grove[0] + random.nextInt(62) - 20,
                        grove[1] + i * 4, 34 + random.nextInt(37));
            }
        }
        for (int weight : new int[] {34, 27, 21}) {
            g.setColor(new Color(weight == 34 ? 0x081926 : weight == 27 ? 0x526175 : 0x35465c));
            g.setStroke(new BasicStroke(weight, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(132, 304, 668, 304);
            g.drawLine(400, 304, 400, 522);
            g.drawLine(400, 522, 668, 522);
        }
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 1, new float[] {5, 8}, 0));
        g.setColor(new Color(0xb0bba9));
        g.drawLine(132, 304, 668, 304);
        g.drawLine(400, 304, 400, 522);
        g.drawLine(400, 522, 668, 522);
        g.setStroke(new BasicStroke(1));
        for (int[] lamp : new int[][] {{212, 288}, {298, 288}, {489, 288}, {577, 288},
                {370, 409}, {483, 505}, {578, 505}, {43, 551}, {164, 582}}) {
            lamp(g, lamp[0], lamp[1]);
        }
        for (Site site : SITES) {
            drawBuilding(g, site);
        }
        drawPortal(g, factor);
        g.setColor(SELF);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        g.drawString("W O R L D   O F   Z U U L", 42, 50);
        g.setColor(new Color(0xf5f5ee));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 42));
        g.drawString("校园迷踪", 39, 102);
        g.setColor(new Color(0xa8bfce));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, Math.max(16, (int) (11 / factor))));
        g.drawString("我的位置", 65, 630);
        g.drawString("同行玩家", 225, 630);
        g.setColor(SELF);
        g.fillOval(42, 617, 13, 13);
        g.setColor(PEER);
        g.fillOval(202, 617, 13, 13);
    }

    /**
     * 以单向虚线和发光门环标明酒吧北面的传送入口，路径从建筑西侧绕行。
     * 此图标仅说明移动规则，玩家标记一律取自快照中的实际位置。
     *
     * @param parent 校园地图画笔
     * @param factor 当前缩放比例
     */
    private static void drawPortal(Graphics2D parent, double factor) {
        Graphics2D g = (Graphics2D) parent.create();
        try {
            Color light = new Color(0xcab6ff);
            int[] xs = {132, 34, 34, 132};
            int[] ys = {304, 304, 159, 159};
            g.setColor(INK);
            g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(xs, ys, xs.length);
            g.setColor(light);
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1, new float[] {5, 8}, 0));
            g.drawPolyline(xs, ys, xs.length);
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawPolyline(new int[] {24, 34, 44}, new int[] {243, 231, 243}, 3);
            glow(g, 132, 159, 62, light, 160);
            g.setColor(INK);
            g.fillOval(108, 126, 48, 66);
            g.setColor(light);
            g.drawOval(108, 126, 48, 66);
            g.setStroke(new BasicStroke(2));
            g.drawArc(114, 132, 36, 54, 65, 260);
            g.setColor(Color.WHITE);
            g.fillPolygon(new int[] {132, 138, 132, 126}, new int[] {146, 159, 172, 159}, 4);
            int size = Math.max(17, (int) (12 / factor));
            g.setFont(new Font("Microsoft YaHei", Font.BOLD, size));
            FontMetrics metrics = g.getFontMetrics();
            String name = "传送室";
            int width = metrics.stringWidth(name) + 25;
            int h = metrics.getHeight() + 8;
            g.setColor(INK);
            g.fillRoundRect(173, 159 - h / 2, width, h, 10, 10);
            g.setColor(light);
            g.drawString(name, 185, 159 + (metrics.getAscent() - metrics.getDescent()) / 2);
        } finally {
            g.dispose();
        }
    }

    /**
     * 绘制湖畔、月光倒影和细碎水纹。
     *
     * @param g 地图画笔
     * @param random 固定种子的装饰随机数源
     */
    private static void drawPond(Graphics2D g, Random random) {
        g.setColor(new Color(0x28495a));
        g.fillOval(48, 411, 218, 153);
        g.setPaint(new GradientPaint(145, 411, new Color(0x122941), 145, 572, new Color(0x235269)));
        g.fillOval(54, 416, 206, 143);
        for (int i = 0; i < 70; i++) {
            int x = random.nextInt(134) - 67;
            int y = 488 + random.nextInt(93) - 46;
            g.setColor(new Color(180, 227, 250, Math.max(12, 104 - Math.abs(x) * 2)));
            g.drawLine(150 + x, y, 155 + x + random.nextInt(16), y);
        }
    }

    /**
     * 绘制三层树冠及背光的针叶树。
     *
     * @param g 地图画笔
     * @param x 树干中心
     * @param y 地面高度
     * @param h 树高
     */
    private static void pine(Graphics2D g, int x, int y, int h) {
        g.setColor(new Color(0x091a28));
        g.fillRect(x - 2, y - h / 2, 4, h / 2);
        for (int i = 2; i >= 0; i--) {
            int top = y - h + i * h / 6;
            int half = h / 6 + i * h / 24;
            int base = top + h / 2;
            g.setColor(new Color(0x0b2631));
            g.fillPolygon(new int[] {x, x - half, x + half}, new int[] {top, base, base}, 3);
            g.setColor(new Color(24, 62 + (2 - i) * 8, 72 + (2 - i) * 6));
            g.fillPolygon(new int[] {x, x - half, x - 2}, new int[] {top, base, base - 3}, 3);
        }
    }

    /**
     * 在路面绘制暖色路灯。
     *
     * @param g 地图画笔
     * @param x 灯柱中心
     * @param y 灯柱底部
     */
    private static void lamp(Graphics2D g, int x, int y) {
        g.setColor(INK);
        g.fillRect(x - 2, y - 24, 4, 25);
        g.fillRect(x - 5, y - 2, 10, 3);
        glow(g, x, y - 25, 35, SELF, 103);
        g.setColor(new Color(0xffedb5));
        g.fillRoundRect(x - 4, y - 29, 8, 10, 4, 4);
        g.setColor(INK);
        g.fillRect(x - 6, y - 31, 12, 3);
    }

    /**
     * 绘制边缘透明的点光源。
     *
     * @param g 地图画笔
     * @param x 圆心横坐标
     * @param y 圆心纵坐标
     * @param radius 半径
     * @param color 光源色
     * @param alpha 中心不透明度
     */
    private static void glow(Graphics2D g, int x, int y, int radius, Color color, int alpha) {
        Color core = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
        Color rim = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
        g.setPaint(new RadialGradientPaint(x, y, radius, new float[] {0, 1}, new Color[] {core, rim}));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }

    /**
     * 以建筑门口为原点绘制门楼、酒吧、教室、实验楼或办公室。
     *
     * @param parent 地图画笔
     * @param site 建筑信息
     */
    private static void drawBuilding(Graphics2D parent, Site site) {
        Graphics2D g = (Graphics2D) parent.create();
        try {
            g.translate(site.x(), site.y());
            g.setColor(new Color(4, 13, 28, 150));
            g.fillOval(-85, -35, 170, 39);
            g.setColor(new Color(0x788394));
            g.fillRect(-34, -18, 68, 6);
            g.fillRect(-39, -12, 78, 5);
            if (site.id().equals("outside")) {
                gate(g);
            } else {
                hall(g, site.id());
            }
        } finally {
            g.dispose();
        }
    }

    /**
     * 绘制中央石拱门、时钟、门柱及门灯。
     *
     * @param g 已平移到入口的画笔
     */
    private static void gate(Graphics2D g) {
        g.setColor(new Color(0x7a8493));
        g.fillRect(-66, -83, 132, 65);
        g.setColor(new Color(0x22354c));
        g.fillRoundRect(-28, -72, 56, 78, 52, 54);
        g.setColor(new Color(0x102536));
        g.fillRect(-28, -43, 56, 27);
        for (int x : new int[] {-67, -40, 30, 57}) {
            g.setColor(new Color(0xb1b1ab));
            g.fillRect(x, -78, 10, 61);
            g.setColor(new Color(0x59697c));
            g.fillRect(x - 2, -26, 14, 10);
            g.fillRect(x - 2, -82, 14, 9);
        }
        g.setColor(new Color(0x243c5a));
        g.fillPolygon(new int[] {-82, -45, 0, 45, 82},
                new int[] {-82, -92, -117, -92, -82}, 5);
        g.setColor(new Color(0xa7a9aa));
        g.fillRect(-76, -85, 152, 5);
        g.setColor(SELF);
        g.fillOval(-11, -106, 22, 22);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2));
        g.drawLine(0, -95, 0, -102);
        g.drawLine(0, -95, 6, -92);
        for (int x : new int[] {-49, 49}) {
            glow(g, x, -48, 30, SELF, 118);
            g.setColor(SELF);
            g.fillRect(x - 4, -54, 8, 13);
        }
    }

    /**
     * 根据建筑用途调整楼层、屋顶、窗灯和入口细节。
     *
     * @param g 已平移到门口的画笔
     * @param room 场景标识
     */
    private static void hall(Graphics2D g, String room) {
        boolean pub = room.equals("pub");
        boolean lab = room.equals("lab");
        boolean theater = room.equals("theater");
        int top = pub ? -68 : lab ? -91 : -80;
        g.setColor(new Color(pub ? 0x885346 : lab ? 0x466079 : 0x696780));
        g.fillRect(-60, top, 120, -18 - top);
        g.setColor(new Color(0x364763));
        g.fillRect(51, top, 9, -18 - top);
        g.fillRect(-60, -24, 120, 6);
        if (lab) {
            g.setColor(new Color(0x233c55));
            g.fillRect(-66, top - 8, 132, 10);
            g.fillRect(21, top - 18, 25, 12);
            g.fillRect(-37, top - 34, 3, 26);
            g.setColor(new Color(0xff9179));
            g.fillOval(-38, top - 36, 5, 5);
        } else {
            g.setColor(new Color(pub ? 0x573847 : 0x2a415f));
            int roof = theater ? 0 : 40;
            g.fillPolygon(new int[] {-73, -roof, roof, 73},
                    new int[] {top, top - 26, top - 26, top}, 4);
            g.setColor(new Color(pub ? 0xe3906b : 0x9aa4ad));
            g.fillRect(-70, top, 140, 4);
        }
        for (int x = -48; x < 55; x += 20) {
            for (int y = top + 10; y < -30; y += 22) {
                g.setColor(INK);
                g.fillRect(x - 2, y - 2, 14, 17);
                g.setColor((x + y) % 3 == 0 ? new Color(0x415d76) : lab ? PEER : SELF);
                g.fillRect(x, y, 10, 13);
                g.setColor(new Color(0x3f4f5b));
                g.drawLine(x + 5, y, x + 5, y + 13);
            }
        }
        g.setColor(new Color(0x142337));
        g.fillRect(-14, -50, 28, 33);
        g.setColor(lab ? PEER : SELF);
        g.fillRect(-10, -46, 8, 22);
        g.fillRect(2, -46, 8, 22);
        if (pub) {
            for (int i = 0; i < 7; i++) {
                g.setColor(i % 2 == 0 ? new Color(0xc65c4b) : new Color(0xffd698));
                g.fillRoundRect(-28 + i * 8, -55, 8, 12, 4, 4);
            }
        } else if (theater) {
            g.setColor(new Color(0xb3acab));
            for (int x : new int[] {-57, -17, 16, 53}) {
                g.fillRect(x, -72, 5, 52);
            }
        }
    }

    /**
     * 在房间入口展示玩家圆标、地名及同伴名称。长名单可通过悬浮说明查看。
     *
     * @param g 地图画笔
     * @param site 场景
     * @param factor 缩放比例
     */
    private void mark(Graphics2D g, Site site, double factor) {
        boolean here = state != null && site.id().equals(state.roomId());
        String peers = companions(site);
        int x = site.x();
        int y = site.y();
        if (here) {
            glow(g, x, y, 48, SELF, 156);
            double progress = elapsed();
            if (progress < 1) {
                int radius = 19 + (int) (progress * 30);
                g.setColor(new Color(255, 207, 128, (int) (200 * (1 - progress))));
                g.setStroke(new BasicStroke(2.5f));
                g.drawOval(x - radius, y - radius, radius * 2, radius * 2);
            }
        }
        if (here || !peers.isEmpty()) {
            if (here) {
                marker(g, peers.isEmpty() ? x : x - 15, y, SELF);
            }
            if (!peers.isEmpty()) {
                marker(g, here ? x + 15 : x, y, PEER);
            }
        }
        int size = Math.max(18, (int) (13 / factor));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, size));
        FontMetrics metrics = g.getFontMetrics();
        int width = metrics.stringWidth(site.title()) + 28;
        int height = size + 15;
        g.setColor(here ? SELF : INK);
        g.fillRoundRect(x - width / 2, y + 20, width, height, 12, 12);
        g.setColor(here ? INK : new Color(0xe6edf7));
        g.drawString(site.title(), x - width / 2 + 14,
                y + 20 + (height + metrics.getAscent() - metrics.getDescent()) / 2);
        if (!peers.isEmpty()) {
            int count = peers.codePointCount(0, peers.length());
            int limit = Math.min(count, 16);
            String names = count > limit ? peers.substring(0, peers.offsetByCodePoints(0, limit)) + "…" : peers;
            g.setFont(new Font("Microsoft YaHei", Font.BOLD, Math.max(15, (int) (11 / factor))));
            FontMetrics detail = g.getFontMetrics();
            while (detail.stringWidth(names) > 208 && limit > 1) {
                names = peers.substring(0, peers.offsetByCodePoints(0, --limit)) + "…";
            }
            int span = detail.stringWidth(names);
            int baseline = y + 20 + height + detail.getAscent() + 3;
            g.setColor(INK);
            g.fillRoundRect(x - span / 2 - 7, baseline - detail.getAscent(), span + 14,
                    detail.getHeight(), 10, 10);
            g.setColor(PEER);
            g.drawString(names, x - span / 2, baseline);
        }
    }

    /**
     * 绘制带有深色人物轮廓的位置标识。
     *
     * @param g 地图画笔
     * @param x 入口横坐标
     * @param y 入口纵坐标
     * @param color 玩家对应颜色
     */
    private static void marker(Graphics2D g, int x, int y, Color color) {
        g.setColor(INK);
        g.fillOval(x - 16, y - 16, 32, 32);
        g.setColor(color);
        g.fillOval(x - 13, y - 13, 26, 26);
        g.setColor(INK);
        g.fillOval(x - 4, y - 8, 8, 8);
        g.fillRoundRect(x - 7, y + 1, 14, 8, 6, 6);
    }
}
