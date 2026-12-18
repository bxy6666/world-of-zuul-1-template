package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * 每个存档各自持有背包与房间物品变化，初始地图始终只读。
 *
 * @param bag 携带物品
 * @param floors 已变化的房间清单，空清单代表该房间已被取空
 * @param enhanced 是否已吃掉魔法饼干
 */
public record Inventory(List<Item> bag, Map<String, List<Item>> floors, boolean enhanced) {
    /** 新游戏只放置一块饼干，名称用于命令，描述用于显示。 */
    static final Item COOKIE = new Item("cookie", "魔法饼干，食用后负重上限增加 5000 g", 50);

    /**
     * 深复制容器，防止调用方绕过命令修改存档。
     *
     * @param bag 背包
     * @param floors 房间清单
     * @param enhanced 饼干效果
     */
    public Inventory {
        bag = List.copyOf(bag);
        Map<String, List<Item>> copied = new HashMap<>();
        floors.forEach((id, items) -> copied.put(id, List.copyOf(items)));
        floors = Map.copyOf(copied);
        if (weight(bag) > limit(enhanced)) {
            throw new IllegalArgumentException("存档背包超重");
        }
    }

    /**
     * 在一个可停留的场景随机放置饼干。
     *
     * @param map 已验证连通性的校园地图
     * @param random 此局随机源
     * @return 初始物品分布
     */
    static Inventory spawn(CampusMap map, RandomGenerator random) {
        List<Room> choices = map.rooms().stream().filter(room -> !room.isPortal()).toList();
        List<Room> publicAreas = choices.stream().filter(Room::cookieSpawn).toList();
        if (!publicAreas.isEmpty()) {
            choices = publicAreas;
        }
        Room room = choices.get(random.nextInt(choices.size()));
        List<Item> initial = new ArrayList<>(room.items());
        initial.add(COOKIE);
        return new Inventory(List.of(), Map.of(room.id(), initial), false);
    }

    /**
     * 读取存档时确认房间存在，并核对饼干在地面、背包和已消耗三种状态中恰占其一。
     *
     * @param map 已加载的地图
     */
    void validate(CampusMap map) {
        for (String id : floors.keySet()) {
            if (map.room(id).isPortal()) {
                throw new IllegalArgumentException("传送室不能存放物品");
            }
        }
        long cookies = bag.stream().filter(COOKIE::equals).count()
                + floors.values().stream().flatMap(List::stream).filter(COOKIE::equals).count();
        if (cookies != (enhanced ? 0 : 1)) {
            throw new IllegalArgumentException("存档中的饼干状态冲突");
        }
    }

    /**
     * 求物品总克数。使用长整数，避免多个大重量相加时溢出。
     *
     * @param items 待称重的物品
     * @return 总克数
     */
    static long weight(List<Item> items) {
        return items.stream().mapToLong(Item::grams).sum();
    }

    /**
     * 根据饼干效果计算负重上限。
     *
     * @param enhanced 是否已生效
     * @return 克数上限
     */
    private static int limit(boolean enhanced) {
        return enhanced ? 15_000 : 10_000;
    }

    /**
     * 预览携带这件地面物品之后的重量。不会移动物品，也不会触发自动存档。
     *
     * @param item 待拾取的物品
     * @return 负重预览
     */
    Pickup preview(Item item) {
        return preview(bag, capacity(), item);
    }

    /**
     * 根据同一帧背包清单预估负重。桌面预览和引擎接收命令时都调用此方法。
     *
     * @param bag 当前随身物品
     * @param capacity 当前负重上限（克）
     * @param item 待拾物品
     * @return 拾取后的负重
     */
    static Pickup preview(List<Item> bag, int capacity, Item item) {
        // 先按 long 求和，再加上物品克数，避免极重物品溢出后误判为可拾取。
        return new Pickup(weight(bag) + item.grams(), capacity);
    }

    /**
     * 负重变化。
     *
     * @param after 拾取后的总重量
     * @param limit 玩家负重上限
     */
    record Pickup(long after, int limit) {
        /**
         * 计算超出负重的部分。
         *
         * @return 超额克数，恰好装满或仍有余量时均为零
         */
        long excess() {
            return Math.max(0, after - limit);
        }
    }

    /**
     * 查询玩家当前的负重上限。
     *
     * @return 最大可携带克数
     */
    public int capacity() {
        return limit(enhanced);
    }

    /**
     * 查询当前存档内实际可拾取的物品。
     *
     * @param room 查询的房间
     * @return 只读清单
     */
    public List<Item> in(Room room) {
        return floors.containsKey(room.id()) ? floors.get(room.id()) : room.items();
    }

    /**
     * 一次替换背包和发生变化的房间，其余房间保持原状。
     *
     * @param room 当前房间
     * @param ground 新的地面清单
     * @param carried 新的背包清单
     * @return 转移后的物品快照
     */
    Inventory transfer(Room room, List<Item> ground, List<Item> carried) {
        Map<String, List<Item>> updated = new HashMap<>(floors);
        updated.put(room.id(), ground);
        return new Inventory(carried, updated, enhanced);
    }

    /**
     * 消耗背包里的饼干。未持有或效果已生效时保持不变。
     *
     * @return 食用后的物品快照
     */
    Inventory eat() {
        List<Item> remaining = new ArrayList<>(bag);
        return !enhanced && remaining.remove(COOKIE) ? new Inventory(remaining, floors, true) : this;
    }
}
