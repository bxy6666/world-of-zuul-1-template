package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 玩家每次成功行动后产生新快照，上一份快照可在写入失败时继续使用。
 *
 * @param name 玩家名
 * @param room 当前位置
 * @param inventory 玩家背包及所在存档内的房间物品
 * @param history 按进入顺序保存的来源房间，末端为栈顶
 */
public record Player(String name, Room room, List<Room> history, Inventory inventory) {
    /**
     * 固定当前快照的返回路径，传送中转站不能作为停留点。
     *
     * @param name 玩家名
     * @param room 当前房间
     * @param inventory 物品快照
     * @param history 返回栈
     */
    public Player {
        if (name == null || name.isBlank() || Objects.requireNonNull(room).isPortal()) {
            throw new IllegalArgumentException("无效玩家或停留点");
        }
        Objects.requireNonNull(inventory);
        history = List.copyOf(history);
        if (history.stream().anyMatch(Room::isPortal)) {
            throw new IllegalArgumentException("返回路径包含传送室");
        }
    }

    /**
     * 创建不额外投放物品的自定义场景玩家。
     *
     * @param name 玩家名
     * @param room 当前房间
     * @param history 返回栈
     */
    Player(String name, Room room, List<Room> history) {
        this(name, room, history, new Inventory(List.of(), Map.of(), false));
    }

    /**
     * 保留当前位置和移动历史，提交物品变更。
     *
     * @param next 更新后的物品快照
     * @param message 操作反馈
     * @return 待保存的命令结果
     */
    CommandResult update(Inventory next, String message) {
        return CommandResult.reply(new Player(name, room, history, next), message);
    }

    /**
     * 以访客身份开始临时游戏。
     *
     * @param start 起点
     */
    Player(Room start) {
        this("访客", start, List.of());
    }

    /**
     * 压入出发点，中转站不进入历史。
     *
     * @param destination 最终落点
     * @return 移动后的玩家
     */
    Player move(Room destination) {
        List<Room> path = new ArrayList<>(history);
        path.add(room);
        return new Player(name, destination, path, inventory);
    }

    /**
     * 弹出最近一次成功移动的出发点。
     *
     * @return 历史为空时返回原玩家
     */
    Player back() {
        int top = history.size() - 1;
        return top < 0 ? this : new Player(name, history.get(top), history.subList(0, top), inventory);
    }
}
