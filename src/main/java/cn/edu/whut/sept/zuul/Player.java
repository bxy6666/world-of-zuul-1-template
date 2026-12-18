package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 玩家每次成功行动后产生新快照，上一份快照可在写入失败时继续使用。
 *
 * @param story 主线调查记录
 * @param journey 探索足迹和步数
 * @param name 玩家名
 * @param room 当前位置
 * @param inventory 玩家背包及所在存档内的房间物品
 * @param history 按进入顺序保存的来源房间，末端为栈顶
 */
public record Player(String name, Room room, List<Room> history, Inventory inventory, Journey journey, Story story) {
    /**
     * 固定当前快照的返回路径，传送中转站不能作为停留点。
     *
     * @param name 玩家名
     * @param room 当前房间
     * @param story 已完成任务
     * @param journey 探索记录
     * @param inventory 物品快照
     * @param history 返回栈
     */
    public Player {
        if (name == null || name.isBlank() || Objects.requireNonNull(room).isPortal()) {
            throw new IllegalArgumentException("无效玩家或停留点");
        }
        Objects.requireNonNull(inventory);
        Objects.requireNonNull(story);
        if (!journey.visited().contains(room.id())) {
            throw new IllegalArgumentException("探索记录缺少当前地点");
        }
        history = List.copyOf(history);
        if (history.stream().anyMatch(Room::isPortal)) {
            throw new IllegalArgumentException("返回路径包含传送室");
        }
    }

    /**
     * 旧存档只能从历史和现有位置还原可证实的访问记录。
     *
     * @param name 玩家名称
     * @param room 当前位置
     * @param history 已知历史
     * @param inventory 物品快照
     */
    Player(String name, Room room, List<Room> history, Inventory inventory) {
        this(name, room, history, inventory, Journey.from(room, history), new Story());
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
        return CommandResult.reply(new Player(name, room, history, next, journey, story), message);
    }

    /**
     * 推进主线，重读已知线索时无需重复写入存档。
     *
     * @param next 新的任务记录
     * @param message 当前反馈
     * @return 任务结果
     */
    CommandResult advance(Story next, String message) {
        Player player = next == story ? this : new Player(name, room, history, inventory, journey, next);
        return CommandResult.reply(player, message);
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
     * @param entrance 进入的场景，可能是传送室
     * @param destination 最终落点
     * @return 移动后的玩家
     */
    Player move(Room entrance, Room destination) {
        List<Room> path = new ArrayList<>(history);
        path.add(room);
        return new Player(name, destination, path, inventory, journey.visit(entrance, destination), story);
    }

    /**
     * 使用已通过 {@link BackCommand} 校验的连续路径构造新快照。
     * 只移动玩家，不撤销背包、物品或任务进度。
     *
     * @param count 从栈顶依次回退的步数，取值为 1 到历史长度
     * @return 一次性更新位置、返回栈和足迹后的玩家
     * @throws IndexOutOfBoundsException 步数未落在有效区间内
     */
    Player back(int count) {
        // 左侧区间留作下次回退，右侧区间累计步数；整段只创建一份待提交快照。
        int target = history.size() - count;
        return new Player(name, history.get(target), history.subList(0, target), inventory,
                journey.retrace(history.subList(target, history.size())), story);
    }
}
