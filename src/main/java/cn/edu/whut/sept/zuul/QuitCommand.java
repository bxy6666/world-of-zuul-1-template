package cn.edu.whut.sept.zuul;

/** 拒绝带参退出，防止误结束当前会话。 */
final class QuitCommand implements GameCommand {
    /** 创建无状态的命令处理器。 */
    QuitCommand() {
    }

    @Override
    public CommandResult execute(Room room, Command command) {
        return !command.arguments().isEmpty()
                ? CommandResult.reply(room, "Quit what?")
                : new CommandResult(room, "", true);
    }
}
