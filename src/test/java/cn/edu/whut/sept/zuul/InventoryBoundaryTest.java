package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/** 连续操作时检查增重、同名物品的选择顺序和失败回滚。 */
class InventoryBoundaryTest {
    /** 饼干本身占 50 克，吃掉后才释放这部分重量并增加上限。 */
    @Test
    void eatingAtFullCapacityFreesTheCookieWeightBeforeTheNextPickup() {
        Room lab = new Room("lab");
        lab.place(new Item("box", "器材箱", 9_950));
        lab.place(Inventory.COOKIE);
        lab.place(new Item("pack", "电源组", 5_050));
        Item pin = new Item("pin", "插针", 1);
        lab.place(pin);
        GameEngine game = new GameEngine(lab, CommandRegistry.standard());

        game.execute("take box");
        Player before = game.execute("take cookie").player();
        assertEquals(10_000, Inventory.weight(before.inventory().bag()));
        assertSame(before, game.execute("take pack").player());
        game.execute("eat cookie");
        Player full = game.execute("take pack").player();
        assertEquals(15_000, Inventory.weight(full.inventory().bag()));
        assertSame(full, game.execute("take pin").player());
        assertEquals(List.of(pin), full.inventory().in(lab));
    }

    /** 存档失败时保留可再次食用的唯一饼干，重试成功后清空背包并增重一次。 */
    @Test
    void failedCookieSaveCanBeRetriedWithoutLosingTheCookie() {
        Room hall = new Room("hall");
        hall.place(Inventory.COOKIE);
        AtomicBoolean writable = new AtomicBoolean(true);
        GameEngine game = new GameEngine(hall, CommandRegistry.standard(), next -> {
            if (!writable.get()) {
                throw new IOException("disk full");
            }
        });
        Player holding = game.execute("take cookie").player();
        writable.set(false);
        CommandResult failure = game.execute("eat cookie");
        assertTrue(failure.message().contains("Save failed"), failure::message);
        assertSame(holding, failure.player());
        assertEquals(List.of(Inventory.COOKIE), holding.inventory().bag());
        assertEquals(10_000, holding.inventory().capacity());

        writable.set(true);
        Player enhanced = game.execute("eat cookie").player();
        assertTrue(enhanced.inventory().bag().isEmpty());
        assertEquals(15_000, enhanced.inventory().capacity());
        assertSame(enhanced, game.execute("eat cookie").player());
    }

    /** 背包与地面都有同名物品时，详情必须预览下一次拾取的那一件。 */
    @Test
    void previewAndPickupAgreeOnWhichDuplicateWouldExceedTheLimit() {
        Item first = new Item("coil", "短线圈", 1_200);
        Item second = new Item("coil", "长线圈", 8_801);
        Room room = new Room("workshop");
        room.place(first);
        room.place(second);
        GameEngine game = new GameEngine(room, CommandRegistry.standard());
        Player carrying = game.execute("take coil").player();
        String preview = game.execute("look COIL").message();
        assertTrue(preview.contains(second.details()), preview);
        assertTrue(preview.contains("超出 1 g"), preview);
        assertSame(carrying, game.execute("take coil").player());

        game.execute("drop coil");
        Inventory swapped = game.execute("take coil").player().inventory();
        assertEquals(List.of(second), swapped.bag());
        assertEquals(List.of(first), swapped.in(room));
    }

    /** 物品无法在传送中转站停留，即使背包和饼干数量都合法也要拒绝该存档。 */
    @Test
    void rejectsSavedItemsStrandedInATransitRoom() {
        CampusMap map = CampusMap.standard();
        Item pin = new Item("pin", "插针", 1);
        Inventory broken = new Inventory(List.of(Inventory.COOKIE), Map.of("portal", List.of(pin)), false);
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> broken.validate(map));
        assertTrue(failure.getMessage().contains("传送室"), failure::getMessage);
    }
}
