package cn.edu.whut.sept.zuul;

/** 执行一条命令。实现无需读取输入或打印反馈。 */
@FunctionalInterface
public interface GameCommand {
    /**
     * 处理当前回合。
     *
     * @param player 当前玩家
     * @param command 玩家输入
     * @return 处理后的房间、反馈和退出标志
     */
    CommandResult execute(Player player, Command command);
}
