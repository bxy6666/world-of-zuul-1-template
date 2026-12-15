package cn.edu.whut.sept.zuul;

/** 沿当前房间的有向出口移动。 */
final class GoCommand implements GameCommand {
    /** 创建无状态的命令处理器。 */
    GoCommand() {
    }

    @Override
    public CommandResult execute(Room room, Command command) {
        if (command.arguments().isEmpty()) {
            return CommandResult.reply(room, "Go where?");
        }
        if (command.arguments().size() != 1) {
            return CommandResult.reply(room, "Use: go <direction>");
        }
        Room next = room.getExit(command.arguments().get(0));
        return next == null
                ? CommandResult.reply(room, "There is no door!")
                : CommandResult.reply(next, next.getLongDescription());
    }
}
