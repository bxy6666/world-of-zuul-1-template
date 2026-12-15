package cn.edu.whut.sept.zuul;

/**
 * 命令执行后的回合快照。
 *
 * @param room 执行后所在的房间
 * @param message 呈现给玩家的文本，空字符串表示无额外消息
 * @param finished 是否结束本局
 */
public record CommandResult(Room room, String message, boolean finished) {
    /**
     * 创建继续游戏的结果。
     *
     * @param room 本轮结束后的房间
     * @param message 操作反馈
     * @return 继续游戏的结果
     */
    public static CommandResult reply(Room room, String message) {
        return new CommandResult(room, message, false);
    }
}
