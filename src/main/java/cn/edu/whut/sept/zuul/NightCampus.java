package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * 夜景画布。后台解码插画，事件线程只绘制已经就绪的画面。
 * 缓存最近五张原画，每个画布另存一份适配当前设备像素尺寸的底图。
 * <p>请求发出到解码完成之间保留上次画面。旧请求可以写入缓存，
 * 只有仍与请求地标同名的结果才会替换可见底图。绘制状态相关的道具之前，
 * 子类通过 {@link #ready()} 确认图片和当前地点一致。</p>
 */
class NightCampus extends JPanel {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 只在事件线程访问，按最近使用的顺序淘汰。 */
    private static final Map<String, BufferedImage> RECENT = new LinkedHashMap<>(6, .75f, true);
    /** 本次请求的插画名。 */
    private String requested = "";
    /** 已完成解码的画面，下一处地点加载期间用于衔接。 */
    private transient BufferedImage picture;
    /** 与画面关联的地标。 */
    private String displayed = "";
    /** 按设备像素缓存底图，逐帧只更新引导线、灯光和粒子。 */
    private transient BufferedImage backdrop;
    /** 计时起点，用经过时间计算位置，不依赖绘制帧数。 */
    private final long epoch = System.nanoTime();
    /** 玩家选择关闭动效时停止刷新。 */
    private boolean motion = true;
    /** 静态背景不需要每帧解码，只更新闪烁星光与近处萤火。 */
    private final Timer clock = new Timer(42, event -> repaint());

    /** 在主菜单上显示湖畔钟楼。 */
    NightCampus() {
        this("cover");
    }

    /**
     * 建立按可见性启停的夜景画布。
     *
     * @param name 初始插画名
     */
    NightCampus(String name) {
        setBackground(NightControls.INK);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                updateClock();
            }
        });
        scene(name);
    }

    /**
     * 读取随游戏发布的插画。
     *
     * @param name 资源名，不含扩展名
     * @return 解码后的静态画面
     * @throws IOException 资源缺失或格式错误
     */
    static BufferedImage load(String name) throws IOException {
        try (var stream = NightCampus.class.getResourceAsStream("/night/" + name + ".jpg")) {
            BufferedImage image = stream == null ? null : ImageIO.read(stream);
            if (image == null) {
                throw new IOException("无法读取场景 " + name);
            }
            return image;
        }
    }

    /**
     * 请求切换场景。异步结果只允许覆盖同名请求，防止快速移动后旧图抢回画面。
     *
     * @param name 当前地标对应的资源名
     */
    final void scene(String name) {
        if (requested.equals(name)) {
            return;
        }
        requested = name;
        BufferedImage cached = RECENT.get(name);
        if (cached != null) {
            showPicture(name, cached);
            return;
        }
        new SwingWorker<BufferedImage, Void>() {
            /**
             * 解码期间保留按键和鼠标的响应。
             *
             * @return 新场景
             * @throws IOException 无法读取资源
             */
            @Override
            protected BufferedImage doInBackground() throws IOException {
                return load(name);
            }

            /** 先更新有限缓存，再检查当前窗口是否仍要显示此图。 */
            @Override
            protected void done() {
                try {
                    BufferedImage image = get();
                    RECENT.put(name, image);
                    if (RECENT.size() > 5) {
                        RECENT.remove(RECENT.keySet().iterator().next());
                    }
                    if (requested.equals(name)) {
                        showPicture(name, image);
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException failure) {
                    System.err.println(failure.getCause().getMessage());
                }
            }
        }.execute();
    }

    /**
     * 切换底图时丢弃上一处的缩放结果。
     *
     * @param name 本次完成解码的地标
     * @param image 对应的原图
     */
    private void showPicture(String name, BufferedImage image) {
        displayed = name;
        picture = image;
        backdrop = null;
        repaint();
    }

    /**
     * 仅在当前资源已解码后允许保存插画截图。
     *
     * @return 是否已有画面
     */
    boolean ready() {
        return picture != null && requested.equals(displayed);
    }

    /**
     * 切换动效。静态模式仍会响应地图状态和窗口尺寸变化。
     *
     * @param enabled 是否开启动效
     */
    final void motion(boolean enabled) {
        motion = enabled;
        updateClock();
        repaint();
    }

    /** 切到其他视图、窗口隐藏或销毁时释放定时任务。 */
    private void updateClock() {
        if (motion && isShowing()) {
            clock.start();
        } else {
            clock.stop();
        }
    }

    /**
     * 根据场景类型选择铺满或等比例完整显示。
     *
     * @param width 插画设计宽度
     * @param height 插画设计高度
     * @return 设计单位到组件像素的转换比例
     */
    double scale(int width, int height) {
        return Math.max((double) getWidth() / width, (double) getHeight() / height);
    }

    /**
     * 铺满画布，保留主体的宽高比，插画与粒子使用同一坐标系。
     *
     * @param graphics Swing 画笔
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            boolean cover = requested.equals("cover");
            int width = cover ? 1300 : 1000;
            int height = cover ? 800 : requested.equals("atlas") ? 850 : 900;
            double scale = scale(width, height);
            g.translate((getWidth() - width * scale) * (cover ? .74 : .5),
                    (getHeight() - height * scale) * .5);
            g.scale(scale, scale);
            if (picture != null) {
                drawBackground(g, width, height);
            }
            effects(g, motion ? (System.nanoTime() - epoch) / 1e9 : 0);
        } finally {
            g.dispose();
        }
    }

    /**
     * 静态底图只在场景或目标像素尺寸变化时缩放一次。
     * 打印和超大窗口直接取原图，避免缓存巨大的中间图或降低截图清晰度。
     *
     * @param g 已变换到插画坐标的画笔
     * @param width 插画逻辑宽度
     * @param height 插画逻辑高度
     */
    private void drawBackground(Graphics2D g, int width, int height) {
        int w = (int) Math.ceil(width * g.getTransform().getScaleX());
        int h = (int) Math.ceil(height * g.getTransform().getScaleY());
        if (isPaintingForPrint() || w >= picture.getWidth() || h >= picture.getHeight() || w < 1 || h < 1) {
            g.drawImage(picture, 0, 0, width, height, null);
            return;
        }
        if (backdrop == null || backdrop.getWidth() != w || backdrop.getHeight() != h) {
            backdrop = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D buffer = backdrop.createGraphics();
            try {
                buffer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                buffer.drawImage(picture, 0, 0, w, h, null);
            } finally {
                buffer.dispose();
            }
        }
        g.drawImage(backdrop, 0, 0, width, height, null);
    }

    /**
     * 星光、月影与萤火采用不同的周期，文字侧压暗夜空。
     *
     * @param g 插画坐标中的画笔
     * @param seconds 动效时间，单位为秒
     */
    void effects(Graphics2D g, double seconds) {
        for (int i = 0; i < 55; i++) {
            double phase = seconds * (1 + i % 5 * .09) + i * 12.5;
            int x = 530 + i * 79 % 735;
            int y = 32 + i * 43 % 242;
            int alpha = (int) (108 + 100 * Math.sin(phase));
            g.setColor(new Color(255, 247, 213, alpha));
            g.fillOval(x, y, 3, 3);
            int wave = (int) (9 * Math.cos(phase * .72));
            g.fillRoundRect(1035 + i * 43 % 55 + wave, 565 + i * 13 % 190, 4 + i % 15, 2, 2, 2);
            if (i < 22) {
                int u = 493 + i * 37 % 725 + (int) (24 * Math.sin(phase * .45));
                int v = 589 + i * 93 % 177 + (int) (18 * Math.cos(phase * .66));
                g.setColor(new Color(255, 208, 112, alpha / 6));
                g.fillOval(u - 6, v - 6, 12, 12);
                g.setColor(new Color(255, 230, 147, alpha));
                g.fillOval(u - 2, v - 2, 4, 4);
            }
        }
        g.setPaint(new GradientPaint(120, 0, new Color(5, 12, 32, 229), 735, 0, new Color(5, 12, 32, 0)));
        g.fillRect(0, 0, 1300, 800);
    }
}
