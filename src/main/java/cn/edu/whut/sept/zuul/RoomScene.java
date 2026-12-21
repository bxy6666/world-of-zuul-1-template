package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.GOLD;
import static cn.edu.whut.sept.zuul.NightControls.MINT;
import static cn.edu.whut.sept.zuul.Story.Flag.AUTHORIZED;
import static cn.edu.whut.sept.zuul.Story.Flag.POWERED;
import static cn.edu.whut.sept.zuul.Story.Flag.RESTORED;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/** 当前场景近景。物品与设备使用已确认的快照，光效只改变画面。 */
final class RoomScene extends NightCampus {
    /** 组件序列化版本。 */
    private static final long serialVersionUID = 1L;

    /**
     * 物品取走后露出的背景区域。源与目标都使用逻辑坐标。
     *
     * @param item 对应的任务物品
     * @param x 房间内的横坐标
     * @param y 房间内的纵坐标
     * @param w 区域宽度
     * @param h 区域高度
     * @param u 遮片图集的横坐标
     * @param v 遮片图集的纵坐标
     */
    private record Patch(String item, int x, int y, int w, int h, int u, int v) { }

    /** 同一件道具被放回原处时恢复原画。 */
    private static final Map<String, Patch> PATCHES = Map.of(
            "activity", new Patch("toolkit", 330, 359, 570, 276, 0, 0),
            "office", new Patch("keycard", 518, 583, 308, 90, 0, 280),
            "theater", new Patch("notebook", 362, 547, 263, 119, 310, 280),
            "warehouse", new Patch("fuse", 452, 558, 170, 34, 0, 400));

    /** 已移走物品的局部背景图集。 */
    private transient BufferedImage cleared;
    /** 当前地点需要覆盖的区域。 */
    private transient Patch patch;
    /** 当前地点，不包含中转站。 */
    private String room = "outside";
    /** 实际完成的剧情节点。 */
    private Set<Story.Flag> flags = Set.of();
    /** 动效偏好随窗口保留。 */
    private boolean animated = true;
    /** 传送只短暂展示入口，落点仍由引擎在一次移动中决定。 */
    private final Timer transit = new Timer(1250, event -> scene(room));

    /** 首屏加载正门，同时在后台准备四处局部背景。 */
    RoomScene() {
        super("outside");
        transit.setRepeats(false);
        new SwingWorker<BufferedImage, Void>() {
            /**
             * 解码共享遮片。
             *
             * @return 物品移走后的局部背景
             * @throws IOException 缺少资源
             */
            @Override
            protected BufferedImage doInBackground() throws IOException {
                return load("cleared");
            }

            /** 在事件线程更新可见图层。 */
            @Override
            protected void done() {
                try {
                    cleared = get();
                    repaint();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException failure) {
                    System.err.println(failure.getCause().getMessage());
                }
            }
        }.execute();
    }

    /**
     * 新命令抵达时立即让出传送画面，避免动画阻塞下一次操作。
     *
     * @param view 游戏确认的房间、物品和剧情
     */
    void display(GameSnapshot view) {
        if (view.inventory() == null) {
            return;
        }
        transit.stop();
        room = view.roomId();
        flags = view.flags();
        Patch area = PATCHES.get(room);
        patch = area != null && view.inventory().ground().stream().noneMatch(i -> i.name().equals(area.item))
                ? area : null;
        if (animated && view.message().startsWith("异常传送室 →")) {
            scene("portal");
            transit.restart();
        } else {
            scene(room);
        }
        repaint();
    }

    /**
     * 静态模式跳过中转站，直接显示已经确定的落点。
     *
     * @param enabled 是否播放环境动效
     */
    void animate(boolean enabled) {
        animated = enabled;
        motion(enabled);
        if (!enabled && transit.isRunning()) {
            transit.stop();
            scene(room);
        }
    }

    /**
     * 移走任务物品的地点还需等到空桌面图块就绪。
     *
     * @return 背景和当前地点必需的图块是否都可用
     */
    @Override
    boolean ready() {
        return super.ready() && (patch == null || cleared != null);
    }

    /** 关闭窗口后不再切换场景。 */
    @Override
    public void removeNotify() {
        transit.stop();
        super.removeNotify();
    }

    /**
     * 先还原空出来的桌面，再根据供电状态绘制照明和设备。
     *
     * @param g 近景坐标中的画笔
     * @param t 动画时间，单位为秒
     */
    @Override
    void effects(Graphics2D g, double t) {
        if (!ready()) {
            return;
        }
        if (transit.isRunning()) {
            vortex(g, t);
            return;
        }
        if (patch != null && cleared != null) {
            Patch p = patch;
            g.drawImage(cleared, p.x, p.y, p.x + p.w, p.y + p.h, 2 * p.u, 2 * p.v,
                    2 * (p.u + p.w), 2 * (p.v + p.h), null);
        }
        boolean powered = flags.contains(POWERED);
        if (powered) {
            light(g, 500, 156, 715, new Color(255, 219, 155), 63);
        }
        switch (room) {
            case "outside" -> {
                light(g, 125, 459, 138, GOLD, pulse(t, 2));
                light(g, 863, 459, 138, GOLD, pulse(t, 0));
                if (powered) {
                    light(g, 500, 527, 212, GOLD, 94);
                }
            }
            case "lab" -> {
                g.setColor(new Color(119, 248, 216, 100 + pulse(t * 3, 1)));
                g.fillRect(463, 524, 22, 4);
                light(g, 581, 425, 198, MINT, pulse(t, 2) / 2);
                g.drawLine(140 + (int) (t * 86 % 235), 404, 140 + (int) (t * 86 % 235), 517);
            }
            case "library" -> light(g, 368, 494, 167, GOLD, pulse(t, 1));
            case "pub" -> {
                for (int i = 0; i < 13; i++) {
                    int x = i * 70;
                    int y = 83 + (int) (81 * Math.abs(Math.sin(x * .006)));
                    light(g, x, y, 42, GOLD, pulse(t, i));
                }
            }
            case "power" -> switchboard(g, powered, t);
            case "data", "control" -> terminal(g, t);
            case "office" -> light(g, 713, 491, 133, GOLD, pulse(t, 1));
            case "activity" -> light(g, 731, 221, 147, GOLD, pulse(t, 2));
            case "warehouse" -> light(g, 570, 475, 123, GOLD, pulse(t * 2, 1));
            case "theater" -> light(g, 501, 218, 227, MINT, pulse(t, 0) / 2);
            default -> { }
        }
        // 每粒浮尘按独立相位平移。时间来自单调时钟，窗口繁忙时不会累积补帧。
        for (int i = 0; i < 43; i++) {
            int x = 78 + (i * 137 % 862) + (int) (Math.sin(t * .6 + i) * 17);
            int y = 790 - (int) ((i * 173 + t * (6 + i % 14)) % 671);
            int alpha = (int) (91 + 89 * Math.sin(i * 2.73 + t * 1.4));
            g.setColor(new Color(255, 231, 171, alpha));
            int r = i % 4 == 0 ? 5 : 3;
            g.fillOval(x, y, r, r);
        }
    }

    /**
     * 维修成功后补齐中间保险丝并切换指示灯。
     *
     * @param g 近景画笔
     * @param powered 供电状态
     * @param t 动效时间
     */
    private static void switchboard(Graphics2D g, boolean powered, double t) {
        if (powered) {
            g.setColor(new Color(0x91b6be));
            g.fillRoundRect(408, 395, 20, 154, 6, 6);
            g.setColor(new Color(0xf2cb8a));
            g.fillRect(416, 406, 4, 132);
            g.setColor(new Color(0x253549));
            g.fillOval(596, 346, 24, 24);
            g.setColor(MINT);
            g.fillOval(664, 346, 24, 24);
        }
        light(g, powered ? 676 : 608, 358, 90, powered ? MINT : new Color(0xff6040), pulse(t * 2, 1) + 65);
    }

    /**
     * 服务器状态灯和主控台随解锁、通关点亮。
     *
     * @param g 近景画笔
     * @param t 动效时间
     */
    private void terminal(Graphics2D g, double t) {
        if (room.equals("data")) {
            for (int i = 0; i < 18; i++) {
                int x = (i % 2 == 0 ? 198 : 796) + i % 3 * 19;
                light(g, x, 201 + i * 123 % 376, 16, MINT, 60 + pulse(t * 3, i));
            }
            if (flags.contains(AUTHORIZED)) {
                light(g, 500, 405, 135, MINT, 130);
            }
        } else {
            boolean restored = flags.contains(RESTORED);
            light(g, 500, 681, 131, restored ? MINT : GOLD, 65 + pulse(t, 0));
            if (restored) {
                for (int i = 0; i < 12; i++) {
                    light(g, i * 88, 380 + (i % 3) * 30, 85, GOLD, 95 + pulse(t, i));
                }
            }
        }
    }

    /**
     * 两层反向旋转的弧线与星屑构成传送门。
     *
     * @param g 插画画笔
     * @param t 动效时间
     */
    private static void vortex(Graphics2D g, double t) {
        for (int i = 0; i < 3; i++) {
            int w = 169 + 21 * i;
            int h = 210 + 26 * i;
            g.setColor(new Color(226, 207, 255, 214 - i * 44));
            g.setStroke(new BasicStroke(5 - i));
            for (int j = 0; j < 3; j++) {
                g.drawArc(500 - w, 402 - h, 2 * w, 2 * h, 120 * j + (int) (t * (i == 1 ? -160 : 110)), 58);
            }
        }
        light(g, 500, 402, 196, new Color(0xc4a6ff), 128 + pulse(t * 2, 0));
    }

    /**
     * 按相位平滑改变光强。
     *
     * @param t 秒数
     * @param phase 相位偏移
     * @return 介于 18 与 106 之间的透明度
     */
    private static int pulse(double t, int phase) {
        return (int) (62 + 44 * Math.sin(2.4 * t + phase));
    }

    /**
     * 柔光中心与背景自然混合。
     *
     * @param g 插画画笔
     * @param x 中心横坐标
     * @param y 中心纵坐标
     * @param radius 半径
     * @param color 灯色
     * @param alpha 中心透明度
     */
    private static void light(Graphics2D g, int x, int y, int radius, Color color, int alpha) {
        int rgb = color.getRGB() & 0xffffff;
        g.setPaint(new RadialGradientPaint(x, y, radius, new float[] {0, 1},
                new Color[] {new Color(rgb | alpha << 24, true), new Color(rgb, true)}));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    }
}
