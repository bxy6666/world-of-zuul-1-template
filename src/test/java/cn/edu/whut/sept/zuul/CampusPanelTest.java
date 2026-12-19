package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
    @Test
    void restoresTheSameSkyAndBuildingsAfterResize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel map = new CampusPanel();
            int[] original = paint(map, 800, 660);
            assertTrue(Arrays.stream(original).distinct().limit(50).count() == 50);
            paint(map, 520, 360);
            assertArrayEquals(original, paint(map, 800, 660));
        });
    }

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

    private static String hover(CampusPanel map, int x, int y) {
        return map.getToolTipText(new MouseEvent(map, MouseEvent.MOUSE_MOVED, 0, 0, x, y, 0, false));
    }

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
}
