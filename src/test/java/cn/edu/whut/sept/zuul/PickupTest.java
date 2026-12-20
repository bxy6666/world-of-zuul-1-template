package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 预览与执行使用相同的重量边界。 */
class PickupTest {
    /** 拾取只改变新快照中的两份物品清单，旧快照保持原样，新清单不能从外部修改。 */
    @Test
    void frameContainsOnlyPersonalListsAndRemainsStableAfterTransfer() {
        GameEngine engine = new GameEngine();
        GameSnapshot before = GameSnapshot.from(engine.state().player(), Map.of(), "", false, engine.saves());
        GameSnapshot after = GameSnapshot.from(engine.execute("take lamp").player(), Map.of(), "", false, engine.saves());
        assertTrue(before.inventory().carried().isEmpty());
        assertEquals("lamp", after.inventory().carried().get(0).name());
        assertEquals(before.inventory().ground().size() - 1, after.inventory().ground().size());
        assertThrows(UnsupportedOperationException.class, () -> after.inventory().carried().clear());
    }

    /** 从恰好装满到超出一克，负重预览与实际拾取结果应一致。 */
    @Test
    void fullBagAllowsExactFitThenRejectsOneMoreGram() {
        GameEngine engine = new GameEngine();
        engine.execute("take lamp");
        Player player = engine.execute("go south").player();
        Inventory.Pickup fit = player.inventory().preview(new Item("battery", "电池", 9400));
        assertEquals(10000, fit.after());
        assertEquals(0, fit.excess());
        Player full = engine.execute("take battery").player();
        assertEquals(fit.after(), Inventory.weight(full.inventory().bag()));
        assertEquals(1, full.inventory().preview(new Item("wire", "跳线", 1)).excess());
        assertSame(full, engine.execute("take wire").player());
    }

    /** 扩容后按新上限预览，重量相加超过整型上限也要保留准确值，且不改动背包。 */
    @Test
    void previewHandlesLargeItemsAndEnhancedCapacityWithoutMutatingTheBag() {
        Item lamp = new Item("lamp", "手电", 600);
        Inventory bag = new Inventory(List.of(lamp), Map.of(), true);
        assertEquals(15000, bag.preview(lamp).limit());
        assertEquals(2147484247L, bag.preview(new Item("box", "大件", Integer.MAX_VALUE)).after());
        assertEquals(List.of(lamp), bag.bag());
    }
}
