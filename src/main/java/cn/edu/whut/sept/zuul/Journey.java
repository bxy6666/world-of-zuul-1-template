package cn.edu.whut.sept.zuul;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 足迹与返回路径分开，原路返回不会擦除已访问的地点。
 *
 * @param visited 已进入过的场景标识
 * @param millis 累计在线时长
 * @param ending 首次通关成绩，未通关时为空
 * @param steps 成功移动和返回的次数
 */
public record Journey(Set<String> visited, long steps, long millis, Score ending) {
    /**
     * 检查并冻结足迹。
     *
     * @param visited 已访问场景
     * @param millis 累计毫秒数
     * @param ending 首次通关成绩
     * @param steps 步数
     */
    public Journey {
        visited = Set.copyOf(visited);
        if (visited.isEmpty() || steps < 0 || millis < 0) {
            throw new IllegalArgumentException("探索记录无效");
        }
    }

    /**
     * 从起始房间或旧版返回路径恢复足迹。
     *
     * @param room 当前房间
     * @param path 返回路径
     * @return 可确认的最少步数和到访地点
     */
    static Journey from(Room room, List<Room> path) {
        Set<String> ids = new HashSet<>();
        path.forEach(place -> ids.add(place.id()));
        ids.add(room.id());
        return new Journey(ids, path.size(), 0, null);
    }

    /**
     * 一步传送同时探访入口与落点。
     *
     * @param via 入口
     * @param end 最终位置
     * @return 更新后的足迹
     */
    Journey visit(Room via, Room end) {
        Set<String> ids = new HashSet<>(visited);
        ids.add(via.id());
        ids.add(end.id());
        return new Journey(ids, steps + 1, millis, ending);
    }

    /**
     * 汇总原路返回经过的全部地点。
     *
     * @param path 本次返回经过的历史记录
     * @return 更新后的足迹
     */
    Journey retrace(List<Room> path) {
        Set<String> ids = new HashSet<>(visited);
        path.forEach(room -> ids.add(room.id()));
        return new Journey(ids, steps + path.size(), millis, ending);
    }

    /**
     * 以当前房间为起点列出本张连通地图的地点及出口，不泄露谜底。
     *
     * @param player 当前玩家
     * @param input 不带参数的地图命令
     * @return 中文探索清单
     */
    static CommandResult map(Player player, Command input) {
        if (!input.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: map");
        }
        List<Room> rooms = new java.util.ArrayList<>();
        rooms.add(player.room());
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            for (String direction : room.directions()) {
                Room next = room.getExit(direction);
                if (!rooms.contains(next)) {
                    rooms.add(next);
                }
            }
        }
        Journey trail = player.journey();
        StringBuilder text = new StringBuilder("探索 ").append(trail.visited.size()).append("/")
                .append(rooms.size()).append(" · ").append(trail.steps).append(" 步");
        for (Room room : rooms) {
            boolean seen = trail.visited.contains(room.id());
            text.append("\n").append(room == player.room() ? "当前位置 " : seen ? "已访问 " : "未访问 ")
                    .append(room.title());
            if (room == player.room()) {
                for (String dir : room.directions()) {
                    text.append("\n  ").append(dir).append(" → ").append(room.getExit(dir).title());
                }
            }
        }
        return CommandResult.reply(player, text.toString());
    }
}
