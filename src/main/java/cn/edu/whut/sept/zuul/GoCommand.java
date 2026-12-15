package cn.edu.whut.sept.zuul;

/** 沿当前房间的有向出口移动。 */
final class GoCommand implements GameCommand {
    /** 创建无状态的命令处理器。 */
    GoCommand() {
    }

    @Override
    public CommandResult execute(Room room, Command command) {
        if (!command.hasSecondWord()) {
            return CommandResult.reply(room, "Go where?");
        }
        Room next = room.getExit(command.getSecondWord());
        return next == null
                ? CommandResult.reply(room, "There is no door!")
                : CommandResult.reply(next, next.getLongDescription());
    }
}
