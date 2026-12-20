package cn.edu.whut.sept.zuul;

/** 拒绝带参退出，防止误结束当前会话。 */
final class QuitCommand implements GameCommand {
    /** 创建无状态的命令处理器。 */
    QuitCommand() {
    }

    /**
     * 仅在命令不带参数时结束当前会话。
     *
     * @param player 退出请求发出时的玩家状态
     * @param command 待检查参数的退出命令
     * @return 无参数时设置结束标志，带参数时提示用法并继续游戏
     */
    @Override
    public CommandResult execute(Player player, Command command) {
        return !command.arguments().isEmpty()
                ? CommandResult.reply(player, "Quit what?")
                : new CommandResult(player, "", true);
    }
}
