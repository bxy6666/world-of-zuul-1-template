package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 本局的游戏进度，位置通过已确认的操作结果整体替换。
 *
 * @param room 当前房间
 * @param finished 是否已经结束
 */
public record GameState(Room room, boolean finished) {
    /**
     * 保证每个会话始终有确定的位置。
     *
     * @param room 当前位置
     * @param finished 退出标志
     */
    public GameState {
        Objects.requireNonNull(room);
    }
}
