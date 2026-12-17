package cn.edu.whut.sept.zuul;

/**
 * 命令执行后的回合快照。
 *
 * @param player 执行后的玩家
 * @param message 呈现给玩家的文本，空字符串表示无额外消息
 * @param action 可选的会话请求，普通命令为空
 * @param finished 是否结束本局
 */
public record CommandResult(Player player, String message, boolean finished, SessionAction action) {
    /**
     * 创建无需额外会话操作的结果。
     *
     * @param player 当前玩家
     * @param message 操作反馈
     * @param finished 是否结束
     */
    public CommandResult(Player player, String message, boolean finished) {
        this(player, message, finished, null);
    }

    /**
     * 创建继续游戏的结果。
     *
     * @param player 本轮结束后的玩家
     * @param message 操作反馈
     * @return 继续游戏的结果
     */
    public static CommandResult reply(Player player, String message) {
        return new CommandResult(player, message, false);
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
