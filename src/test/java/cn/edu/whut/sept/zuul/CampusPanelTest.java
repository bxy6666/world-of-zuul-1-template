package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** 在事件线程上离屏绘制，验证缩放后的真实像素和鼠标命中区域。 */
class CampusPanelTest {
    /**
     * 窗口缩小再恢复后，逐像素比较两次同尺寸绘制的地图。
     *
     * @throws Exception 事件线程执行绘制失败或等待被中断
     */
    @Test
    void restoresTheSameSkyAndBuildingsAfterResize() throws Exception {
        var ref = new java.util.concurrent.atomic.AtomicReference<CampusPanel>();
        SwingUtilities.invokeAndWait(() -> ref.set(new CampusPanel()));
        CampusPanel map = ref.get();
        // 真实插画在后台解码。固定动效时间后比较缩放前后的静态图层。
        var ready = new java.util.concurrent.atomic.AtomicBoolean();
        for (int retry = 0; retry < 200 && !ready.get(); retry++) {
            Thread.sleep(15);
            SwingUtilities.invokeAndWait(() -> ready.set(map.ready()));
        }
        assertTrue(ready.get());
        SwingUtilities.invokeAndWait(() -> {
            map.motion(false);
            int[] original = paint(map, 800, 660);
            assertTrue(Arrays.stream(original).distinct().limit(50).count() == 50);
            paint(map, 520, 360);
            assertArrayEquals(original, paint(map, 800, 660));
        });
    }

    /**
     * 确认缩放后能命中居中的场景，禁用面板时不再提示可返回的步数。
     *
     * @throws Exception 事件线程更新面板失败或等待被中断
     */
    @Test
    void hitTestingReversesCenteringAndScaleAfterResize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel map = new CampusPanel();
            assertNull(hover(map, 0, 0));
            GameEngine game = new GameEngine();
            game.execute("go south");
            Player player = game.state().player();
            map.display(GameSnapshot.from(player, Map.of(player.name(), "lab", "Lin", "outside"),
                    "", false, game.saves()));
            map.route(List.of("outside"), count -> { });
            paint(map, 600, 330);
            assertNull(hover(map, 40, 183));
            String gate = hover(map, 250, 183);
            assertTrue(gate.contains("校园正门 · 已探访 · 可返回 1 步"), gate);
            assertTrue(gate.contains("同伴 Lin"), gate);
            assertTrue(hover(map, 250, 276).contains("计算机实验室 · 我在此处"));
            assertTrue(hover(map, 150, 87).contains("随机传送"));
            map.setEnabled(false);
            assertFalse(hover(map, 250, 183).contains("可返回"));
        });
    }

    /**
     * 模拟鼠标悬停，读取组件在该位置提供的提示。
     *
     * @param map 待检查的校园地图
     * @param x 相对面板左边缘的横坐标
     * @param y 相对面板上边缘的纵坐标
     * @return 命中地点的提示，空白区域返回 {@code null}
     */
    private static String hover(CampusPanel map, int x, int y) {
        return map.getToolTipText(new MouseEvent(map, MouseEvent.MOUSE_MOVED, 0, 0, x, y, 0, false));
    }

    /**
     * 按指定尺寸绘制一帧离屏地图。
     *
     * @param map 待绘制的面板
     * @param width 画面宽度，单位为像素
     * @param height 画面高度，单位为像素
     * @return 按行排列的整幅画面像素
     */
    private static int[] paint(CampusPanel map, int width, int height) {
        map.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D pen = image.createGraphics();
        try {
            map.paint(pen);
            return image.getRGB(0, 0, width, height, null, 0, width);
        } finally {
            pen.dispose();
        }
    }

    /**
     * 只有相邻地标能产生方向命令。缩放后点击地名与建筑等价，双击的第二次事件不重复发送。
     *
     * @throws Exception 事件线程调度失败
     */
    @Test
    void clicksRespectTheConfirmedExitsAndDisabledState() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel map = new CampusPanel();
            var sent = new java.util.ArrayList<String>();
            map.walk(sent::add);
            GameEngine game = new GameEngine();
            Player player = game.state().player();
            map.display(GameSnapshot.from(player, Map.of(), "", false, game.saves()));
            paint(map, 500, 425);
            click(map, 188, 331, 1);
            click(map, 188, 331, 2);
            click(map, 317, 222, 1);
            click(map, 432, 114, 1);
            assertEquals(List.of("go south", "go east"), sent);
            game.execute("go west");
            map.display(GameSnapshot.from(game.state().player(), Map.of(), "", false, game.saves()));
            assertTrue(hover(map, 58, 345).contains("已锁"));
            click(map, 57, 92, 1);
            assertEquals("go north", sent.get(2));
            map.setEnabled(false);
            click(map, 57, 92, 1);
            assertEquals(3, sent.size());
        });
    }

    /**
     * 派发一次地图左键操作。
     *
     * @param map 受测地图
     * @param x 横坐标
     * @param y 纵坐标
     * @param count 点击序号
     */
    private static void click(CampusPanel map, int x, int y, int count) {
        map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, 0, 0, x, y, count, false, MouseEvent.BUTTON1));
    }
}
