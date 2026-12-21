package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import org.junit.jupiter.api.Test;

/** 每个房间必须有可解码的近景，避免离线运行时出现空画面。 */
class NightArtTest {
    /** 构建独立的资源检查用例。 */
    NightArtTest() {
    }

    /**
     * 地图锚点、粒子和物品遮片均依赖套图的设计尺寸。
     *
     * @throws IOException 图片缺失或损坏
     */
    @Test
    void packagedLandmarksMatchTheirDesignCoordinates() throws IOException {
        for (Room room : CampusMap.standard().rooms()) {
            checkSize(room.id(), 2000, 1800);
        }
        checkSize("atlas", 2000, 1700);
        checkSize("cover", 2600, 1600);
        checkSize("cleared", 1160, 872);
    }

    /**
     * 在测试线程解码，验证游戏所用的实际资源。
     *
     * @param name 资源标识
     * @param width 预期宽度
     * @param height 预期高度
     * @throws IOException 无法读取插画
     */
    private static void checkSize(String name, int width, int height) throws IOException {
        var image = NightCampus.load(name);
        assertEquals(width, image.getWidth(), name);
        assertEquals(height, image.getHeight(), name);
    }
}
