package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Cursor;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** 组件测试只构造地图，不创建顶层窗口，可在无显示器的 CI 中运行。 */
class RoutePreviewTest {
    /** 回退摘要从最近一站开始，长路线省略中间站时仍显示重复经过的终点。 */
    @Test
    void summariesPreserveTheNearestStopAndRepeatedDestinations() {
        List<String> path = List.of("outside", "theater", "outside", "lab");
        assertEquals("计算机实验室", RouteDialog.summary(path, 1));
        assertEquals("计算机实验室  →  校园正门", RouteDialog.summary(path, 2));
        assertEquals("计算机实验室  →  校园正门  →  阶梯教室", RouteDialog.summary(path, 3));
        assertEquals("计算机实验室  →  …  →  校园正门", RouteDialog.summary(path, 4));
    }

    /**
     * 在缩放地图上悬停时，提示返回最近一次到访所需步数，且不提交移动请求。
     *
     * @throws Exception 事件线程中的地图交互失败或等待中断
     */
    @Test
    void scaledMapUsesNearestOccurrenceAndHoverIsReadOnly() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel panel = new CampusPanel();
            AtomicInteger requested = new AtomicInteger();
            panel.route(List.of("outside", "theater", "outside", "lab"), requested::set);
            panel.setSize(500, 330);
            MouseEvent gate = move(panel, 200, 183);
            assertTrue(panel.getToolTipText(gate).contains("返回 2 步"));
            assertEquals(Cursor.HAND_CURSOR, panel.getCursor().getType());
            assertFalse(panel.getToolTipText(move(panel, 100, 87)).contains("可返回"));
            assertEquals(Cursor.DEFAULT_CURSOR, panel.getCursor().getType());
            assertNull(panel.getToolTipText(move(panel, 0, 0)));
            panel.route(List.of(), requested::set);
            assertFalse(panel.getToolTipText(gate).contains("可返回"));
            assertEquals(0, requested.get());
        });
    }

    /**
     * 向地图派发鼠标移动事件，供光标状态与提示文字共用同一落点。
     *
     * @param map 接收事件的地图组件
     * @param x 相对组件左边缘的横坐标
     * @param y 相对组件上边缘的纵坐标
     * @return 已派发的移动事件
     */
    private static MouseEvent move(CampusPanel map, int x, int y) {
        MouseEvent event = new MouseEvent(map, MouseEvent.MOUSE_MOVED, 0, 0, x, y, 0, false);
        map.dispatchEvent(event);
        return event;
    }
}
