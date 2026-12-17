package cn.edu.whut.sept.zuul;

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
 * @param positions 当前在线玩家和位置
 * @param message 本次操作或同伴动态
 * @param visited 个人已探索场景
 * @param finished 会话是否已结束
 */
public record GameSnapshot(String player, String roomId, String roomTitle, List<String> directions,
        Map<String, String> positions, String message, boolean finished, Set<String> visited) {
    /**
     * 生成不会随后续移动改变的视图。
     *
     * @param player 本人名称
     * @param roomId 房间标识
     * @param roomTitle 场景标题
     * @param directions 出口
     * @param positions 在线位置
     * @param message 操作反馈
     * @param visited 已访问场景
     * @param finished 结束标记
     */
    public GameSnapshot {
        directions = List.copyOf(directions);
        positions = Map.copyOf(positions);
        visited = Set.copyOf(visited);
    }
}
