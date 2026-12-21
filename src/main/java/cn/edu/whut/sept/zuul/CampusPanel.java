package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.GOLD;
import static cn.edu.whut.sept.zuul.NightControls.MINT;
import static cn.edu.whut.sept.zuul.NightControls.MUTED;
import static cn.edu.whut.sept.zuul.NightControls.TEXT;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import javax.swing.SwingUtilities;

/**
 * 在校园鸟瞰图上投影真实出口、个人行程与同伴。
 *
 * <p>地标坐标用于绘制和命中测试，能否直接前往取决于快照的出口。
 * 对于既是相邻出口又在历史中的地点，左键沿出口行走并压入新记录，
 * 右键打开返回预览，确认后才消耗返回栈。进入传送室时只发送方向，
 * 预览过程不调用随机数生成器。</p>
 */
final class CampusPanel extends NightCampus {
    /** Swing 序列化版本。 */
    private static final long serialVersionUID = 1L;
    /** 地图设计宽度。 */
    private static final int WIDTH = 1000;
    /** 地图设计高度。 */
    private static final int HEIGHT = 850;
    /** 深色地名底板。 */
    private static final Color INK = new Color(8, 19, 37, 233);
    /** 传送室的紫色指引。 */
    private static final Color VIOLET = new Color(0xd9bfff);
    /** 门禁受限的线路、锁和地名共用同一颜色。 */
    private static final Color LOCKED = new Color(0xffab95);

    /**
     * 门口锚点，同时用于路线、文字和鼠标命中。
     *
     * @param id 房间标识
     * @param title 地名
     * @param x 横坐标
     * @param y 纵坐标
     */
    private record Site(String id, String title, int x, int y) { }

    /** 位置按插画的设计尺寸记录，南北路绕过湖湾与楼群。 */
    private static final List<Site> SITES = List.of(
            new Site("portal", "异常传送室", 113, 203), new Site("activity", "学生活动中心", 326, 233),
            new Site("library", "图书馆", 611, 182), new Site("data", "数据中心", 866, 241),
            new Site("pub", "校园酒吧", 158, 436), new Site("outside", "校园正门", 387, 478),
            new Site("theater", "阶梯教室", 634, 413), new Site("control", "中央控制室", 870, 476),
            new Site("warehouse", "地下仓库", 119, 694), new Site("lab", "计算机实验室", 377, 713),
            new Site("office", "管理办公室", 612, 663), new Site("power", "配电室", 862, 725));
    /** 按地标标识查找对应入口。 */
    private static final Map<String, Site> INDEX = SITES.stream().collect(Collectors.toMap(Site::id, s -> s));

    /**
     * 只描述插画中一段路的曲线。移动方向取自快照。
     *
     * @param start 第一端
     * @param end 第二端
     * @param ax 第一个控制点横坐标
     * @param ay 第一个控制点纵坐标
     * @param bx 第二个控制点横坐标
     * @param by 第二个控制点纵坐标
     */
    private record Road(String start, String end, int ax, int ay, int bx, int by) {
        /**
         * 生成与当前行进方向一致的曲线。
         *
         * @param from 玩家所在的起点
         * @return 从当前位置出发的有向曲线
         */
        CubicCurve2D curve(String from) {
            Site a = INDEX.get(start);
            Site b = INDEX.get(end);
            return start.equals(from) ? new CubicCurve2D.Double(a.x, a.y, ax, ay, bx, by, b.x, b.y)
                    : new CubicCurve2D.Double(b.x, b.y, bx, by, ax, ay, a.x, a.y);
        }
    }

    /** 中心线的控制点与背景图中的道路重合。 */
    private static final List<Road> ROADS = List.of(
            new Road("pub", "portal", 57, 390, 35, 267), new Road("pub", "outside", 229, 461, 292, 445),
            new Road("outside", "theater", 477, 443, 538, 478), new Road("pub", "warehouse", 103, 476, 38, 610),
            new Road("outside", "lab", 310, 526, 292, 640), new Road("theater", "library", 719, 310, 687, 228),
            new Road("activity", "library", 439, 221, 520, 155), new Road("library", "data", 717, 181, 743, 239),
            new Road("data", "control", 970, 285, 975, 394), new Road("lab", "office", 463, 727, 505, 670),
            new Road("office", "power", 720, 643, 748, 731));

    /** 末尾为上一次经过的地点。 */
    private List<String> history = List.of();
    /** 确认返回后的步数回调。 */
    private transient IntConsumer onBack;
    /** 方向命令与其他控件共用同一个入口。 */
    private transient Consumer<String> onWalk;
    /** 最近一次有效的画面。 */
    private transient GameSnapshot state;
    /** 指针所在的地标。 */
    private transient Site hover;
    /** 到达时间用于短暂的落点提示。 */
    private long arrived;

    /** 地标左键优先走相邻道路，右键可选择历史记录中更早的同名地点。 */
    CampusPanel() {
        super("atlas");
        setToolTipText("校园地图");
        MouseAdapter mouse = new MouseAdapter() {
            /**
             * 预览出口与行程。
             *
             * @param event 指针坐标
             */
            @Override
            public void mouseMoved(MouseEvent event) {
                preview(siteAt(event));
            }

            /**
             * 离开地图便恢复图例。
             *
             * @param event 离开事件
             */
            @Override
            public void mouseExited(MouseEvent event) {
                preview(null);
            }

            /**
             * 移动只发送方向词，随机落点和门禁继续交由游戏引擎判断。
             *
             * @param event 按键、次数与落点
             */
            @Override
            public void mouseClicked(MouseEvent event) {
                Site site = siteAt(event);
                if (site == null || event.getClickCount() != 1 || !isEnabled()) {
                    return;
                }
                String direction = direction(site);
                int steps = stepsAt(site);
                if (!direction.isEmpty() && SwingUtilities.isLeftMouseButton(event)) {
                    onWalk.accept("go " + direction);
                } else if (steps > 0 && (SwingUtilities.isLeftMouseButton(event)
                        || SwingUtilities.isRightMouseButton(event))) {
                    RouteDialog.open(SwingUtilities.getWindowAncestor(CampusPanel.this), history, steps, onBack);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /**
     * 绑定相邻地点的点击操作。
     *
     * @param action 由窗口提交移动命令
     */
    void walk(Consumer<String> action) {
        onWalk = action;
    }

    /**
     * 更新返回记录。回退将消耗历史，与走相反方向是两种不同操作。
     *
     * @param path 最早至最近的到访记录
     * @param action 玩家明确选定的站数
     */
    void route(List<String> path, IntConsumer action) {
        history = List.copyOf(path);
        onBack = action;
        preview(hover);
    }

    /**
     * 按地图标识显示地名。
     *
     * @param id 地标标识
     * @return 中文地名，未知时保留原标识
     */
    static String siteTitle(String id) {
        Site site = INDEX.get(id);
        return site == null ? id : site.title;
    }

    /**
     * 查找这座建筑对应的直接出口。
     *
     * @param site 选中的地点
     * @return 方向词，无出口时为空串
     */
    private String direction(Site site) {
        return site == null || !isEnabled() || onWalk == null || state == null || state.finished()
                ? "" : state.directionTo(site.id);
    }

    /**
     * 查找最近一次到访。
     *
     * @param site 指针下的地标
     * @return 回退步数，零表示没有可用记录
     */
    private int stepsAt(Site site) {
        if (site == null || !isEnabled() || onBack == null || state != null && state.finished()) {
            return 0;
        }
        int index = history.lastIndexOf(site.id);
        return index < 0 ? 0 : history.size() - index;
    }

    /**
     * 更新指针和高亮，停在同一地标时不重复提交绘制。
     *
     * @param site 当前悬停地标
     */
    private void preview(Site site) {
        boolean clickable = !direction(site).isEmpty() || stepsAt(site) > 0;
        setCursor(Cursor.getPredefinedCursor(clickable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (hover != site) {
            hover = site;
            repaint();
        }
    }

    /**
     * 禁用地图时一并清除手形光标和路线提示。
     *
     * @param enabled 是否允许操作
     */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) {
            preview(null);
        }
    }

    /**
     * 同一场景内拾取或联机同伴移动时，不重复播放落点动画。
     *
     * @param snapshot 当前玩家的确认快照
     */
    void display(GameSnapshot snapshot) {
        if (state == null || !snapshot.roomId().equals(state.roomId())) {
            arrived = System.nanoTime();
        }
        state = snapshot;
        repaint();
    }

    /**
     * 地图与场景近景不同，缩放时必须展示完整边界。
     *
     * @param width 插画宽度
     * @param height 插画高度
     * @return 等比例缩放系数
     */
    @Override
    double scale(int width, int height) {
        return Math.min((double) getWidth() / width, (double) getHeight() / height);
    }

    /**
     * 把指针坐标逆变换回设计画布，窗口边缘留白不触发移动。
     *
     * @param event 组件坐标中的事件
     * @return 命中的建筑或地名，没有则为空
     */
    private Site siteAt(MouseEvent event) {
        double factor = scale(WIDTH, HEIGHT);
        if (factor <= 0) {
            return null;
        }
        double x = (event.getX() - getWidth() / 2.0) / factor + WIDTH / 2.0;
        double y = (event.getY() - getHeight() / 2.0) / factor + HEIGHT / 2.0;
        for (Site site : SITES) {
            if (Math.abs(x - site.x) <= 97 && y >= site.y - 128 && y <= site.y + 63) {
                return site;
            }
        }
        return null;
    }

    /**
     * 汇总同伴名单。
     *
     * @param site 地标
     * @return 排序后的名字
     */
    private String companions(Site site) {
        if (state == null || state.positions().size() < 2) {
            return "";
        }
        return state.positions().entrySet().stream().filter(e -> site.id.equals(e.getValue()))
                .map(Map.Entry::getKey).filter(name -> !name.equals(state.player())).sorted()
                .collect(Collectors.joining("、"));
    }

    /**
     * 相邻地标提示可执行操作，非相邻历史地标提示回退站数。
     *
     * @param event 指针事件
     * @return 悬浮说明，空白处返回空值
     */
    @Override
    public String getToolTipText(MouseEvent event) {
        Site site = siteAt(event);
        if (site == null) {
            return null;
        }
        String peers = companions(site);
        String status = state != null && site.id.equals(state.roomId()) ? " · 我在此处"
                : state != null && state.visited().contains(site.id) ? " · 已探访" : " · 未探访";
        int count = stepsAt(site);
        boolean direct = !direction(site).isEmpty();
        String note = site.id.equals("portal") ? " · 从酒吧向北进入，随机传送" : "";
        if (direct) {
            String warning = PuzzleCommands.boundary(state.flags(), site.id);
            note += warning.isEmpty() ? " · 点击前往" : " · " + warning;
        }
        if (count > 0) {
            note += " · 可返回 " + count + " 步，" + (direct ? "右键" : "点击") + "选择路线";
        }
        return site.title + status + note + (peers.isEmpty() ? "" : " · 同伴 " + peers);
    }

    /**
     * 绘制导向线、人物和进度。动画仅提供视觉反馈，不参与命令计时。
     *
     * @param g 插画坐标中的画笔
     * @param seconds 动效时间
     */
    @Override
    void effects(Graphics2D g, double seconds) {
        double factor = scale(WIDTH, HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (state != null) {
            for (Road road : ROADS) {
                String room = state.roomId();
                Site to = INDEX.get(road.start.equals(room) ? road.end : road.start);
                if ((road.start.equals(room) || road.end.equals(room)) && !direction(to).isEmpty()) {
                    guide(g, road.curve(room), to, seconds);
                }
            }
            if (state.flags().contains(Story.Flag.POWERED)) {
                for (Site site : SITES) {
                    if (!site.id.equals("portal")) {
                        glow(g, site.x, site.y - 34, 72, GOLD, 72);
                    }
                }
            }
        }
        g.setColor(VIOLET);
        g.setStroke(new BasicStroke(3));
        g.drawArc(70, 96, 86, 100, (int) (seconds * 54), 102);
        for (Site site : SITES) {
            mark(g, site, factor, seconds);
        }
        if (factor >= .39) {
            legend(g, factor);
        }
    }

    /**
     * 沿道路中段绘制流动光点。两端留给建筑入口，避免光带穿过屋顶。
     *
     * @param g 地图画笔
     * @param curve 有向道路
     * @param to 目标地点
     * @param seconds 动画时间
     */
    private void guide(Graphics2D g, CubicCurve2D curve, Site to, double seconds) {
        boolean locked = !PuzzleCommands.boundary(state.flags(), to.id).isEmpty();
        Color color = locked ? LOCKED : to.id.equals("portal") ? VIOLET : hover == to ? GOLD : MINT;
        g.setColor(color);
        g.setStroke(new BasicStroke(hover == to ? 6 : 3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1, new float[] {9, 9}, 0));
        int first = curve.getY1() - curve.getY2() > 140 ? 41 : 15;
        int last = curve.getY2() - curve.getY1() > 140 ? 59 : 85;
        g.draw(segment(curve, first / 100.0, last / 100.0));
        double progress = (first + (last - first) * (seconds * .58 % 1)) / 100;
        Point2D pos = point(curve, locked ? .5 : progress);
        int x = (int) pos.getX();
        int y = (int) pos.getY();
        if (locked) {
            g.setStroke(new BasicStroke(4));
            g.drawArc(x - 7, y - 12, 14, 15, 0, 180);
            g.fillRoundRect(x - 11, y - 5, 22, 16, 5, 5);
        } else {
            glow(g, x, y, 23, color, 137);
            g.setColor(TEXT);
            g.fillOval(x - 5, y - 5, 10, 10);
        }
    }

    /**
     * 由两端的位置和切线确定同一条贝塞尔曲线的中段，避免逐帧采样成折线。
     *
     * @param c 有向道路
     * @param start 起始进度
     * @param end 结束进度
     * @return 精确截出的中段
     */
    private static CubicCurve2D segment(CubicCurve2D c, double start, double end) {
        Point2D a = point(c, start);
        Point2D b = point(c, end);
        double dt = end - start;
        Point2D u = tangent(c, start);
        Point2D v = tangent(c, end);
        return new CubicCurve2D.Double(a.getX(), a.getY(), a.getX() + u.getX() * dt, a.getY() + u.getY() * dt,
                b.getX() - v.getX() * dt, b.getY() - v.getY() * dt, b.getX(), b.getY());
    }

    /**
     * 三次曲线的导数除以三，直接作为子曲线的控制点偏移量。
     *
     * @param c 有向曲线
     * @param t 零至一的进度
     * @return 位置处的切向量
     */
    private static Point2D tangent(CubicCurve2D c, double t) {
        double u = 1 - t;
        return new Point2D.Double(u * u * (c.getCtrlX1() - c.getX1()) + 2 * u * t * (c.getCtrlX2() - c.getCtrlX1())
                + t * t * (c.getX2() - c.getCtrlX2()), u * u * (c.getCtrlY1() - c.getY1())
                + 2 * u * t * (c.getCtrlY2() - c.getCtrlY1()) + t * t * (c.getY2() - c.getCtrlY2()));
    }

    /**
     * 在三次贝塞尔曲线上按进度取样。
     *
     * @param c 有向曲线
     * @param t 零至一的进度
     * @return 图上位置
     */
    private static Point2D point(CubicCurve2D c, double t) {
        double u = 1 - t;
        return new Point2D.Double(u * u * u * c.getX1() + 3 * u * u * t * c.getCtrlX1()
                + 3 * u * t * t * c.getCtrlX2() + t * t * t * c.getX2(),
                u * u * u * c.getY1() + 3 * u * u * t * c.getCtrlY1()
                + 3 * u * t * t * c.getCtrlY2() + t * t * t * c.getY2());
    }

    /**
     * 在指定位置绘制柔光。
     *
     * @param g 画笔
     * @param x 中心横坐标
     * @param y 中心纵坐标
     * @param radius 半径
     * @param color 光色
     * @param alpha 中心透明度
     */
    private static void glow(Graphics2D g, int x, int y, int radius, Color color, int alpha) {
        g.setPaint(new java.awt.RadialGradientPaint(x, y, radius, new float[] {0, 1},
                new Color[] {new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha),
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)}));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }

    /**
     * 显示位置、相邻目标、同伴和到达动画。
     *
     * @param g 地图画笔
     * @param site 当前地标
     * @param factor 缩放系数
     * @param seconds 动效时间
     */
    private void mark(Graphics2D g, Site site, double factor, double seconds) {
        boolean here = state != null && site.id.equals(state.roomId());
        boolean seen = state != null && state.visited().contains(site.id);
        boolean direct = !direction(site).isEmpty();
        boolean selected = hover == site && (direct || stepsAt(site) > 0);
        int x = site.x;
        int y = site.y;
        if (factor < .39) {
            if (here || direct || !companions(site).isEmpty()) {
                int radius = here ? 32 : 17;
                g.setColor(INK);
                g.fillOval(x - radius - 6, y - radius - 6, 2 * radius + 12, 2 * radius + 12);
                g.setColor(here ? GOLD : direct && !PuzzleCommands.boundary(state.flags(), site.id).isEmpty()
                        ? LOCKED : MINT);
                g.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
            }
            return;
        }
        Color link = direct && !PuzzleCommands.boundary(state.flags(), site.id).isEmpty() ? LOCKED : MINT;
        int size = Math.min(29, Math.max(20, (int) (12 / factor)));
        g.setFont(CampusWindow.font(size).deriveFont(Font.BOLD));
        var fm = g.getFontMetrics();
        int w = fm.stringWidth(site.title) + 30;
        int h = size + 14;
        int top = y + 14;
        g.setColor(here ? GOLD : INK);
        g.fillRoundRect(x - w / 2, top, w, h, 12, 12);
        if (direct || selected) {
            g.setStroke(new BasicStroke(selected ? 4 : 2));
            g.setColor(selected ? GOLD : link);
            g.drawRoundRect(x - w / 2, top, w, h, 12, 12);
        }
        g.setColor(here ? INK : selected ? GOLD : direct ? link : seen ? TEXT : MUTED);
        g.drawString(site.title, x - fm.stringWidth(site.title) / 2,
                top + (h + fm.getAscent() - fm.getDescent()) / 2);
        if (here) {
            double age = (System.nanoTime() - arrived) / 550_000_000.0;
            if (seconds > 0 && age < 1) {
                int r = 20 + (int) (age * 45);
                g.setColor(new Color(255, 214, 145, (int) (192 * (1 - age))));
                g.setStroke(new BasicStroke(3));
                g.drawOval(x - r, y - r, 2 * r, 2 * r);
            }
            glow(g, x, y - 9, 44, GOLD, 146);
            g.setColor(INK);
            g.fillOval(x - 20, y - 31, 40, 40);
            g.setColor(GOLD);
            g.fillOval(x - 16, y - 27, 32, 32);
            g.setColor(INK);
            g.fillOval(x - 5, y - 21, 10, 10);
            g.fillRoundRect(x - 9, y - 10, 18, 10, 8, 8);
        }
        String peers = companions(site);
        if (!peers.isEmpty()) {
            g.setColor(MINT);
            g.fillOval(x + 24, y - 17, 15, 15);
            if (factor > .62) {
                g.setFont(CampusWindow.font(16));
                String names = peers.codePointCount(0, peers.length()) > 8
                        ? peers.substring(0, peers.offsetByCodePoints(0, 7)) + "…" : peers;
                int width = g.getFontMetrics().stringWidth(names);
                g.setColor(INK);
                g.fillRoundRect(x - width / 2 - 5, top + h, width + 10, 24, 8, 8);
                g.setColor(MINT);
                g.drawString(names, x - width / 2, top + h + 18);
            }
        }
    }

    /**
     * 在图下缘保留探索统计与当前鼠标操作。
     *
     * @param g 地图画笔
     * @param factor 缩放系数
     */
    private void legend(Graphics2D g, double factor) {
        g.setColor(INK);
        g.fillRect(0, 795, WIDTH, 55);
        g.setFont(CampusWindow.font(Math.min(28, Math.max(18, (int) (12 / factor)))));
        int count = stepsAt(hover);
        String line = "";
        if (!direction(hover).isEmpty()) {
            String reason = PuzzleCommands.boundary(state.flags(), hover.id);
            String action = "go " + direction(hover) + "   ·   ";
            line = action + (!reason.isEmpty() ? reason : hover.id.equals("portal") ? "异常传送室 · 随机抵达"
                    : hover.title + (count == 0 ? "" : "    ·    右键 back " + count));
        } else if (count > 0) {
            line = "back " + count + "   ·   " + RouteDialog.summary(history, count);
        }
        if (line.isEmpty()) {
            int x = 27;
            for (var key : List.of(Map.entry("我的位置", GOLD), Map.entry("相邻出口", MINT),
                    Map.entry("已探访", TEXT), Map.entry("未探访", MUTED))) {
                g.setColor(key.getValue());
                if (key.getValue() == MUTED) {
                    g.setStroke(new BasicStroke(2));
                    g.drawOval(x, 816, 13, 13);
                } else {
                    g.fillOval(x, 816, 13, 13);
                }
                g.drawString(key.getKey(), x + 24, 830);
                x += 65 + g.getFontMetrics().stringWidth(key.getKey());
            }
        } else {
            g.setColor(TEXT);
            while (g.getFontMetrics().stringWidth(line) > 725 && g.getFont().getSize() > 16) {
                g.setFont(g.getFont().deriveFont(g.getFont().getSize2D() - 1));
            }
            g.drawString(line, 26, 830);
        }
        g.setFont(CampusWindow.font(Math.min(28, Math.max(18, (int) (12 / factor)))));
        g.setColor(GOLD);
        String progress = "探索  " + (state == null ? 0 : state.visited().size()) + " / " + SITES.size();
        g.drawString(progress, 974 - g.getFontMetrics().stringWidth(progress), 830);
    }
}
