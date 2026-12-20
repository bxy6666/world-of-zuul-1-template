package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * 用 Java2D 绘制校园夜景。静态地形与建筑按画布尺寸缓存，玩家标记随快照单独更新。
 * 十二处地标以地图标识定位，访问轨迹与同伴位置均来自本人的服务端快照。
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

    /** 与校园地图对应的十二处地标，按北至南、从西到东排列。 */
    private static final List<Site> SITES = List.of(
            new Site("portal", "异常传送室", 100, 174),
            new Site("activity", "学生活动中心", 300, 174),
            new Site("library", "图书馆", 500, 174),
            new Site("data", "数据中心", 700, 174),
            new Site("pub", "校园酒吧", 100, 366),
            new Site("outside", "校园正门", 300, 366),
            new Site("theater", "阶梯教室", 500, 366),
            new Site("control", "中央控制室", 700, 366),
            new Site("warehouse", "地下仓库", 100, 552),
            new Site("lab", "计算机实验室", 300, 552),
            new Site("office", "管理办公室", 500, 552),
            new Site("power", "配电室", 700, 552));
    /** 地名与画面共用同一份地标数据。 */
    private static final Map<String, Site> INDEX = SITES.stream().collect(Collectors.toMap(Site::id, site -> site));
    /** 探访过的地名用亮色区分，未访问的地名保留低饱和度底色。 */
    private static final Color VISITED = new Color(0xf1f6ff);
    /** 还未抵达的地点。 */
    private static final Color UNSEEN = new Color(0x9cb6cc);

    /** 仅用于复现校园底图，和前往传送室时使用的会话随机源相互独立。 */
    private static final long LANDSCAPE_SEED = 730L;
    /** 画布的随机序列仅由 Swing 事件线程在重建缓存时使用。 */
    private final Random landscapeRandom = new Random(LANDSCAPE_SEED);

    /** 本人最近收到的返回栈，末尾是上一站。 */
    private List<String> history = List.of();
    /** 提交经玩家确认的回退步数。 */
    private transient IntConsumer onBack;
    /** 悬停中的回退步数，零表示不预览。 */
    private int hover;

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
        MouseAdapter mouse = new MouseAdapter() {
            /**
             * 预览指针下地标对应的最近一条返回路线。
             *
             * @param event 含面板内指针坐标的移动事件
             */
            @Override
            public void mouseMoved(MouseEvent event) {
                preview(stepsAt(siteAt(event)));
            }

            /**
             * 指针离开地图时清除路线高亮并恢复默认光标。
             *
             * @param event 离开地图面板的鼠标事件
             */
            @Override
            public void mouseExited(MouseEvent event) {
                preview(0);
            }

            /**
             * 左键单击可返回的地点时，打开路线选择框供玩家确认步数。
             *
             * @param event 用于判断地标、鼠标按键和点击次数的事件
             */
            @Override
            public void mouseClicked(MouseEvent event) {
                int steps = stepsAt(siteAt(event));
                if (steps > 0 && SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 1) {
                    RouteDialog.open(SwingUtilities.getWindowAncestor(CampusPanel.this), history, steps, onBack);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /**
     * 更新可供选择的返回路径。
     *
     * @param path 从旧到新的房间标识
     * @param action 确认步数后调用
     */
    void route(List<String> path, IntConsumer action) {
        history = List.copyOf(path);
        onBack = action;
        preview(0);
    }

    /**
     * 按地图标识取出中文地名。
     *
     * @param id 场景标识
     * @return 未知地点保留原标识
     */
    static String siteTitle(String id) {
        Site site = INDEX.get(id);
        return site == null ? id : site.title();
    }

    /**
     * 计算地图上的最近返回步数。
     *
     * @param site 指针下的地标
     * @return 零表示不能返回该点
     */
    private int stepsAt(Site site) {
        if (site == null || !isEnabled() || onBack == null) {
            return 0;
        }
        // 地图默认选择最近的一次到访，列表仍保留所有同名地点供玩家改选。
        int index = history.lastIndexOf(site.id());
        return index < 0 ? 0 : history.size() - index;
    }

    /**
     * 高亮可返回的建筑和对应路线。
     *
     * @param count 回退步数
     */
    private void preview(int count) {
        if (hover != count) {
            hover = count;
            setCursor(Cursor.getPredefinedCursor(count > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            repaint();
        }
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

    /**
     * 定位鼠标下的地标。
     *
     * @param event 组件坐标下的鼠标事件
     * @return 命中地标或空值
     */
    private Site siteAt(MouseEvent event) {
        double factor = scale();
        if (factor <= 0) {
            return null;
        }
        // 将 prepare 中的居中平移和缩放逆向还原，窗口留白不属于地标热区。
        double x = (event.getX() - getWidth() / 2.0) / factor + WIDTH / 2.0;
        double y = (event.getY() - getHeight() / 2.0) / factor + HEIGHT / 2.0;
        for (Site site : SITES) {
            if (Math.abs(x - site.x()) < 92 && y > site.y() - 116 && y < site.y() + 65) {
                return site;
            }
        }
        return null;
    }

    /**
     * 汇总地标的探访状态、通行提示和同伴名单。
     *
     * @param event 提供面板内悬停坐标的鼠标事件
     * @return 地标提示文本，指针落在空白区域时返回 {@code null}
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        Site site = siteAt(event);
        if (site == null) {
            return null;
        }
        String peers = companions(site);
        String status = state != null && site.id().equals(state.roomId())
                ? " · 我在此处" : visited(site) ? " · 已探访" : " · 未探访";
        int count = stepsAt(site);
        String note = site.id().equals("portal") ? " · 从酒吧向北进入，随机传送" : "";
        if (count > 0) {
            note = " · 可返回 " + count + " 步，点击选择路线";
        }
        return site.title() + status + note + (peers.isEmpty() ? "" : " · 同伴 " + peers);
    }

    /**
     * 按显示尺寸缓存校园背景，每次重绘在背景上叠加地标状态和图例。
     *
     * @param graphics Swing 提供的地图绘图上下文
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        double factor = scale();
        if (factor <= 0) {
            return;
        }
        // 高分屏与打印时按实际设备比例缓存背景，防止建筑细节被低分辨率缓存放大。
        double density = Math.max(1, Math.min(2, ((Graphics2D) graphics).getTransform().getScaleX()));
        int width = (int) Math.ceil(getWidth() * density);
        int height = (int) Math.ceil(getHeight() * density);
        if (landscape == null || landscape.getWidth() != width || landscape.getHeight() != height) {
            landscape = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D background = landscape.createGraphics();
            try {
                background.scale(density, density);
                prepare(background, factor);
                drawLandscape(background, factor);
            } finally {
                background.dispose();
            }
        }
        graphics.drawImage(landscape, 0, 0, getWidth(), getHeight(), null);
        Graphics2D overlay = (Graphics2D) graphics.create();
        try {
            prepare(overlay, factor);
            for (Site site : SITES) {
                mark(overlay, site, factor);
            }
            legend(overlay, factor);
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
        g.setPaint(new GradientPaint(0, -20, new Color(0x08152e), 0, 130, new Color(0x456786)));
        g.fillRect(-edge, -height, edge * 3, height * 2);
        // 重建缓存前回到同一序列。窗口由大变小再恢复时，星星和树林仍在原处。
        landscapeRandom.setSeed(LANDSCAPE_SEED);
        for (int i = 0; i < 210; i++) {
            g.setColor(new Color(228, 241, 255, 50 + landscapeRandom.nextInt(160)));
            int size = 1 + landscapeRandom.nextInt(2);
            g.fillOval(landscapeRandom.nextInt(1200) - 200, landscapeRandom.nextInt(235) - 120, size, size);
        }
        glow(g, 713, 36, 78, new Color(0xbedcfb), 100);
        g.setColor(new Color(0xffedc7));
        g.fillOval(693, 15, 40, 40);
        g.setColor(new Color(0x33506f));
        g.fillOval(702, 10, 36, 36);
        for (int layer = 0; layer < 3; layer++) {
            Polygon ridge = new Polygon();
            ridge.addPoint(-edge, 160);
            for (int x = -edge; x <= edge * 2 + 40; x += 37) {
                int y = 95 + layer * 16 + (int) (Math.sin(x * 0.02 + layer) * 14);
                ridge.addPoint(x, y - landscapeRandom.nextInt(20));
            }
            ridge.addPoint(edge * 2, 160);
            g.setColor(new Color(new int[] {0x324c6d, 0x213b56, 0x112d41}[layer]));
            g.fillPolygon(ridge);
        }
        g.setPaint(new GradientPaint(0, 134, new Color(0x16394b), 0, 650, new Color(0x081b2b)));
        g.fillRect(-edge, 136, edge * 3, height * 2);
        for (int i = 0; i < 2800; i++) {
            int x = landscapeRandom.nextInt(1400) - 300;
            int y = landscapeRandom.nextInt(680) + 136;
            g.setColor(new Color(100, 171, 158, landscapeRandom.nextInt(62)));
            g.drawLine(x, y, x + landscapeRandom.nextInt(5) + 1, y - 1);
        }
        for (int x = -200; x <= 1000; x += 14) {
            pine(g, x, 141 + landscapeRandom.nextInt(24), 23 + landscapeRandom.nextInt(39));
        }
        for (int[] grove : new int[][] {{0, 150}, {191, 134}, {390, 130}, {575, 142}, {775, 144},
                {42, 309}, {178, 300}, {368, 320}, {639, 286}, {751, 300}, {-12, 415}, {402, 433},
                {600, 393}, {735, 423}, {192, 512}, {364, 528}, {594, 506}, {769, 524}, {12, 579},
                {191, 576}, {572, 572}, {759, 570}}) {
            for (int i = 0; i < 9; i++) {
                pine(g, grove[0] + landscapeRandom.nextInt(64) - 24, grove[1] + i * 4, 30 + landscapeRandom.nextInt(39));
            }
        }
        drawRoads(g);
        for (int[] light : new int[][] {{400, 163}, {600, 163}, {200, 355}, {400, 355}, {400, 542},
                {600, 542}, {39, 444}, {230, 451}, {570, 255}, {757, 258}}) {
            lamp(g, light[0], light[1]);
        }
        for (Site site : SITES) {
            drawBuilding(g, site);
        }
        g.setColor(new Color(0xf4f4ee));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 31));
        g.drawString("校园迷踪", 32, 48);
        g.setColor(SELF);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 15));
        g.drawString("W O R L D   O F   Z U U L", 175, 46);
    }

    /**
     * 绘制十条双向道路和一条单向传送通道。南北向道路绕开建筑和地名。
     *
     * @param g 地图画笔
     */
    private static void drawRoads(Graphics2D g) {
        Path2D paths = new Path2D.Double();
        paths.moveTo(300, 174);
        paths.lineTo(700, 174);
        paths.moveTo(100, 366);
        paths.lineTo(500, 366);
        paths.moveTo(300, 552);
        paths.lineTo(700, 552);
        for (int[] bend : new int[][] {{100, 366, 23, 552}, {300, 366, 213, 552},
                {500, 174, 589, 366}, {700, 174, 777, 366}}) {
            int x = bend[0];
            int top = bend[1];
            int side = bend[2];
            int bottom = bend[3];
            paths.moveTo(x, top);
            paths.curveTo(side, top, side, top + 20, side, top + 76);
            paths.lineTo(side, bottom - 38);
            paths.quadTo(side, bottom, x, bottom);
        }
        for (int weight : new int[] {24, 19, 15}) {
            g.setColor(new Color(weight == 24 ? 0x091c2d : weight == 19 ? 0x617084 : 0x35485f));
            g.setStroke(new BasicStroke(weight, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(paths);
        }
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 1, new float[] {5, 8}, 0));
        g.setColor(new Color(0xb5bdaa));
        g.draw(paths);
        Path2D portal = new Path2D.Double();
        portal.moveTo(100, 366);
        portal.quadTo(23, 366, 23, 328);
        portal.lineTo(23, 250);
        portal.quadTo(23, 174, 100, 174);
        g.setColor(INK);
        g.setStroke(new BasicStroke(11, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(portal);
        g.setColor(new Color(0xcbb6ff));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 1, new float[] {5, 7}, 0));
        g.draw(portal);
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[] {15, 23, 31}, new int[] {284, 273, 284}, 3);
        g.setStroke(new BasicStroke(1));
    }

    /**
     * 显示玩家标记、已访和未访图例以及本局进度。
     *
     * @param g 地图画笔
     * @param factor 当前缩放比例
     */
    private void legend(Graphics2D g, double factor) {
        int size = Math.min(24, Math.max(16, (int) (11 / factor)));
        g.setFont(new Font("Microsoft YaHei", Font.PLAIN, size));
        int y = 637;
        if (hover > 0) {
            Site target = INDEX.get(history.get(history.size() - hover));
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(PEER);
            g.drawRoundRect(target.x() - 90, target.y() - 119, 180, 179, 23, 23);
            g.setFont(g.getFont().deriveFont(Font.BOLD));
            String value = "返回 " + hover + " 步    " + RouteDialog.summary(history, hover);
            g.drawString(value, 40, y);
            return;
        }
        boolean peers = state != null && state.positions().size() > 1;
        String[] names = peers ? new String[] {"我的位置", "同行玩家", "已探访", "未探访"}
                : new String[] {"我的位置", "已探访", "未探访"};
        Color[] colors = peers ? new Color[] {SELF, PEER, VISITED, UNSEEN}
                : new Color[] {SELF, VISITED, UNSEEN};
        for (int i = 0; i < names.length; i++) {
            int x = 42 + (peers ? 149 : 180) * i;
            g.setColor(colors[i]);
            if (i == names.length - 1) {
                g.setStroke(new BasicStroke(2));
                g.drawOval(x, y - 11, 10, 10);
            } else {
                g.fillOval(x, y - 11, 11, 11);
            }
            g.drawString(names[i], x + 22, y);
        }
        long count = SITES.stream().filter(this::visited).count();
        String value = "探索  " + count + " / " + SITES.size();
        g.setColor(SELF);
        g.setFont(g.getFont().deriveFont(Font.BOLD));
        g.drawString(value, 762 - g.getFontMetrics().stringWidth(value), y);
    }

    /**
     * 检查玩家是否亲自经过某处，传送经过的中转站也计入进度。
     *
     * @param site 目标场景
     * @return 是否已探访
     */
    private boolean visited(Site site) {
        return state != null && state.visited().contains(site.id());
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
            g.scale(0.80, 0.80);
            g.setColor(new Color(4, 13, 28, 150));
            g.fillOval(-85, -35, 170, 39);
            g.setColor(new Color(0x788394));
            g.fillRect(-34, -18, 68, 6);
            g.fillRect(-39, -12, 78, 5);
            switch (site.id()) {
                case "outside" -> gate(g);
                case "portal" -> portal(g);
                case "library" -> library(g);
                case "activity" -> activity(g);
                case "control", "data" -> tower(g, site.id().equals("control"));
                case "power", "warehouse" -> utilities(g, site.id().equals("power"));
                default -> hall(g, site.id());
            }
        } finally {
            g.dispose();
        }
    }

    /**
     * 用双层发光圆环表示不能停留的传送入口。
     *
     * @param g 入口画笔
     */
    private static void portal(Graphics2D g) {
        Color light = new Color(0xcab6ff);
        glow(g, 0, -57, 77, light, 172);
        g.setColor(INK);
        g.fillOval(-34, -105, 68, 90);
        g.setColor(light);
        g.setStroke(new BasicStroke(5));
        g.drawOval(-34, -105, 68, 90);
        g.setStroke(new BasicStroke(2));
        g.drawArc(-26, -97, 52, 74, 70, 252);
        g.setColor(Color.WHITE);
        g.fillPolygon(new int[] {0, 8, 0, -8}, new int[] {-79, -60, -41, -60}, 4);
        for (int side : new int[] {-1, 1}) {
            g.setColor(light);
            g.fillOval(side * 47 - 3, -81, 6, 6);
            g.fillOval(side * 52 - 2, -52, 4, 4);
        }
    }

    /**
     * 绘制有圆顶和石柱的图书馆。
     *
     * @param g 门口画笔
     */
    private static void library(Graphics2D g) {
        g.setColor(new Color(0x668a93));
        g.fillArc(-39, -111, 78, 78, 0, 180);
        g.setColor(new Color(0xa6c4c9));
        g.fillRect(-3, -117, 6, 9);
        g.fillRect(-68, -81, 136, 8);
        g.fillRect(-66, -27, 132, 10);
        g.setColor(new Color(0x182d48));
        g.fillRect(-62, -74, 124, 48);
        for (int x = -56; x <= 56; x += 22) {
            g.setColor(new Color(0xc9bec0));
            g.fillRect(x - 4, -74, 9, 48);
            if (x < 48) {
                g.setColor(SELF);
                g.fillRoundRect(x + 6, -65, 10, 32, 9, 9);
            }
        }
        g.setColor(INK);
        g.fillRoundRect(-15, -94, 30, 20, 5, 5);
        g.setColor(SELF);
        g.fillRect(-11, -90, 10, 12);
        g.fillRect(2, -90, 10, 12);
    }

    /**
     * 在活动中心屋顶绘制旗帜，入口为连续拱窗。
     *
     * @param g 门口画笔
     */
    private static void activity(Graphics2D g) {
        g.setColor(new Color(0x975b56));
        g.fillRoundRect(-68, -79, 136, 62, 10, 10);
        g.setColor(new Color(0xc9967c));
        g.fillRect(-72, -82, 144, 9);
        g.fillRect(-62, -94, 124, 12);
        g.setColor(INK);
        g.fillRect(-2, -123, 4, 32);
        g.setColor(new Color(0xff836a));
        g.fillPolygon(new int[] {1, 28, 1}, new int[] {-123, -115, -105}, 3);
        for (int i = -2; i <= 2; i++) {
            g.setColor(INK);
            g.fillRoundRect(i * 25 - 10, -64, 20, 46, 18, 18);
            g.setColor(SELF);
            g.fillRoundRect(i * 25 - 7, -61, 14, 34, 14, 14);
        }
    }

    /**
     * 用通信塔与蓝色灯带分别标识控制室和数据中心。
     *
     * @param g 门口画笔
     * @param control 是否为中央控制室
     */
    private static void tower(Graphics2D g, boolean control) {
        Color ice = new Color(0x8eddfa);
        if (control) {
            g.setColor(new Color(0x536885));
            g.fillPolygon(new int[] {-28, 28, 36, -36}, new int[] {-88, -88, -17, -17}, 4);
            g.setColor(INK);
            g.fillRect(-47, -86, 94, 30);
            g.fillRect(-2, -121, 4, 32);
            g.fillRect(-32, -97, 64, 12);
            g.setColor(ice);
            for (int x = -42; x < 42; x += 18) {
                g.fillRect(x, -81, 13, 18);
            }
            g.setColor(SELF);
            g.fillRect(-7, -44, 14, 26);
            g.setColor(new Color(0xff9276));
            g.fillOval(-4, -124, 8, 8);
        } else {
            for (int i = -1; i < 2; i++) {
                int x = 42 * i;
                int top = i == 0 ? -102 : -77;
                g.setColor(new Color(0x57728a));
                g.fillRect(x - 20, top, 40, -17 - top);
                g.setColor(INK);
                g.fillRect(x - 17, top + 4, 34, -26 - top);
                for (int y = top + 9; y < -23; y += 10) {
                    g.setColor(ice);
                    g.fillRect(x - 12, y, 15, 4);
                    g.setColor(PEER);
                    g.fillRect(x + 8, y, 4, 4);
                }
            }
        }
    }

    /**
     * 地下仓库以卷帘门标明入口，配电室用闪电符号和通风格栅区分。
     *
     * @param g 门口画笔
     * @param power 是否为配电室
     */
    private static void utilities(Graphics2D g, boolean power) {
        g.setColor(new Color(power ? 0x687887 : 0x73605a));
        g.fillRect(-64, -77, 128, 61);
        g.setColor(new Color(0x374b60));
        g.fillPolygon(new int[] {-75, -32, 32, 75}, new int[] {-77, -99, -99, -77}, 4);
        g.setColor(new Color(0xbab9b3));
        g.fillRect(-71, -79, 142, 6);
        g.setColor(INK);
        g.fillRect(-41, -67, 82, 51);
        if (power) {
            g.setColor(SELF);
            g.fillPolygon(new int[] {1, 17, 5, 15, -10, -4, -16},
                    new int[] {-63, -63, -48, -48, -20, -39, -39}, 7);
            for (int i : new int[] {-35, 22}) {
                for (int j = 0; j < 5; j++) {
                    g.setColor(new Color(0x8a9eac));
                    g.fillRect(i, -59 + j * 8, 13, 4);
                }
            }
        } else {
            g.setColor(new Color(0x7f8b99));
            for (int j = 0; j < 4; j++) {
                g.fillRect(-38, -64 + j * 8, 76, 6);
            }
            g.setColor(SELF);
            g.fillRect(-37, -25, 74, 5);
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
        int size = Math.min(25, Math.max(18, (int) (11.5 / factor)));
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, size));
        FontMetrics metrics = g.getFontMetrics();
        int width = metrics.stringWidth(site.title()) + (here ? 22 : 35);
        int height = size + 12;
        int left = x - width / 2;
        int top = y + 16;
        g.setColor(here ? SELF : INK);
        g.fillRoundRect(left, top, width, height, 10, 10);
        g.setColor(here ? INK : visited(site) ? VISITED : UNSEEN);
        int center = top + height / 2;
        if (!here) {
            g.setStroke(new BasicStroke(1.8f));
            if (visited(site)) {
                g.fillOval(left + 9, center - 4, 9, 9);
            } else {
                g.drawOval(left + 9, center - 4, 8, 8);
            }
        }
        g.drawString(site.title(), left + (here ? 11 : 24),
                center + (metrics.getAscent() - metrics.getDescent()) / 2);
        if (!peers.isEmpty() && factor >= 0.64) {
            int limit = Math.min(10, peers.codePointCount(0, peers.length()));
            g.setFont(new Font("Microsoft YaHei", Font.BOLD, Math.max(14, (int) (10 / factor))));
            FontMetrics detail = g.getFontMetrics();
            String names = peers;
            while (detail.stringWidth(names) > 148 && limit > 1) {
                names = peers.substring(0, peers.offsetByCodePoints(0, --limit)) + "…";
            }
            int span = detail.stringWidth(names);
            int baseline = top + height + detail.getAscent();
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
