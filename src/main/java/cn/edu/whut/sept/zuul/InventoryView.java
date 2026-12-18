package cn.edu.whut.sept.zuul;

import java.util.List;

/**
 * 玩家当前地点的可见物品，不暴露其他房间的初始布置。
 *
 * @param ground 地面物品
 * @param carried 随身物品
 * @param capacity 负重上限
 * @param misplaced 可以找回的物品
 */
record InventoryView(List<Item> ground, List<Item> carried, int capacity, List<Item> misplaced) {
    /**
     * 在网络反序列化后也保持清单只读。
     *
     * @param ground 地面物品
     * @param carried 随身物品
     * @param capacity 负重上限
     * @param misplaced 可找回的物品
     */
    InventoryView {
        ground = List.copyOf(ground);
        carried = List.copyOf(carried);
        misplaced = List.copyOf(misplaced);
    }

    /**
     * 生成当前玩家的物品视图。
     *
     * @param player 当前玩家
     * @return 已确认的地面与背包清单
     */
    static InventoryView of(Player player) {
        Inventory inventory = player.inventory();
        return new InventoryView(inventory.in(player.room()), inventory.bag(),
                inventory.capacity(), PuzzleCommands.misplaced(player));
    }

    /**
     * 给出物品的位置及可用操作。
     *
     * @param item 当前物品
     * @param inBag 是否在背包里
     * @return 操作说明
     */
    String describe(Item item, boolean inBag) {
        String use = switch (item.name()) {
            case "keycard" -> "在酒吧刷卡开仓";
            case "notebook" -> "阅读实验笔记中的线索";
            case "toolkit", "fuse" -> "在配电室和另一件维修物资配合使用";
            case "cookie" -> "食用后负重上限增加 5000 g";
            default -> "可随身携带或留在房间";
        };
        if (inBag) {
            return use + " · 可放下";
        }
        Inventory.Pickup load = Inventory.preview(carried, capacity, item);
        return use + " · 拾取后 " + load.after() + " / " + capacity + " g"
                + (load.excess() == 0 ? " · 可拾取" : " · 超出 " + load.excess() + " g");
    }
}
