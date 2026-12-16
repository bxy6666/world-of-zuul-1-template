package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 本局的游戏进度，位置通过已确认的操作结果整体替换。
 *
 * @param player 当前玩家
 * @param finished 是否已经结束
 */
public record GameState(Player player, boolean finished) {
    /**
     * 保证每个会话始终有确定的位置。
     *
     * @param player 当前玩家
     * @param finished 退出标志
     */
    public GameState {
        Objects.requireNonNull(player);
    }

    /**
     * 查询当前玩家的位置。
     *
     * @return 当前房间
     */
    public Room room() {
        return player.room();
    }
}
