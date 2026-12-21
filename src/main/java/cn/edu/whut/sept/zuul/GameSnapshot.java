package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 发送给单个窗口的游戏视图，只包含值和房间标识，避免序列化循环引用的地图。
 *
 * @param player 本人名称
 * @param roomId 本人位置
 * @param roomTitle 当前位置的中文名称
 * @param directions 当前位置可用的出口
 * @param exits 方向到紧邻地标的映射，传送室保留入口而不预先抽取落点
 * @param positions 当前在线玩家和位置
 * @param message 本次操作或同伴动态
 * @param visited 个人已探索场景
 * @param inventory 仅本人可见的物品清单
 * @param history 最早至最近的可返回地点
 * @param flags 已完成的剧情节点
 * @param ending 首次通关时冻结的成绩，未通关为空
 * @param saves 本人进度摘要与显示偏好，连接被拒时为空
 * @param finished 会话是否已结束
 */
public record GameSnapshot(String player, String roomId, String roomTitle, List<String> directions,
        Map<String, String> exits, Map<String, String> positions, String message, boolean finished,
        Set<String> visited, InventoryView inventory, List<String> history, SaveView saves, Set<Story.Flag> flags, Score ending) {
    /**
     * 从引擎已确认的状态构造视图。
     *
     * @param player 本人
     * @param positions 各玩家位置
     * @param message 本人操作结果
     * @param saves 从同一局读取的存档摘要
     * @param finished 是否结束
     * @return 界面可以安全读取的状态
     */
    static GameSnapshot from(Player player, Map<String, String> positions, String message,
            boolean finished, SaveView saves) {
        Room room = player.room();
        Map<String, String> paths = new LinkedHashMap<>();
        for (String direction : room.directions()) {
            paths.put(direction, room.getExit(direction).id());
        }
        return new GameSnapshot(player.name(), room.id(), room.title(), List.copyOf(paths.keySet()), paths,
                positions, message, finished, player.journey().visited(), InventoryView.of(player),
                player.history().stream().map(Room::id).toList(), saves, player.story().done(),
                player.journey().ending());
    }

    /**
     * 只从本次快照寻找可直达的方向，远处建筑不能直接生成移动命令。
     *
     * @param destination 玩家选择的地标
     * @return 对应的方向词，无直接出口时为空串
     */
    String directionTo(String destination) {
        return directions.stream().filter(dir -> destination.equals(exits.get(dir))).findFirst().orElse("");
    }

    /**
     * 缩短桌面移动反馈，保留传送、回退步数和读档说明。控制台仍显示原始英文房间描述。
     *
     * @param result 引擎成功提交、位置发生变化的命令结果
     * @return 目的地或首行事件说明，附上保存状态
     */
    static String arrival(CommandResult result) {
        String destination = result.room().title();
        String notice = result.message().equals(result.room().getLongDescription())
                ? "到达 " + destination : result.message().lines().findFirst().orElse(destination);
        return notice + " · 已保存";
    }

    /**
     * 生成不会随后续移动改变的视图。
     *
     * @param player 本人名称
     * @param roomId 房间标识
     * @param roomTitle 场景标题
     * @param directions 出口
     * @param exits 方向及其相邻地点，旧版服务端缺少该字段
     * @param positions 在线位置
     * @param message 操作反馈
     * @param visited 已访问场景
     * @param inventory 已提交的物品状态
     * @param history 保留重复到访的地点顺序
     * @param flags 当前存档的剧情进度
     * @param ending 首次通关快照
     * @param saves 本人存档菜单
     * @param finished 结束标记
     */
    public GameSnapshot {
        directions = List.copyOf(directions);
        exits = exits == null ? Map.of() : Map.copyOf(exits);
        positions = Map.copyOf(positions);
        visited = Set.copyOf(visited);
        history = List.copyOf(history);
        flags = Set.copyOf(flags);
    }
}
