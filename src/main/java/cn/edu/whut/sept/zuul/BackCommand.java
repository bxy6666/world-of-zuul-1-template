package cn.edu.whut.sept.zuul;

/** 沿成功移动的历史逐步回退，允许从单向出口返回。 */
final class BackCommand implements GameCommand {
    /** 创建返回命令。 */
    BackCommand() {
    }

    @Override
    public CommandResult execute(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: back");
        }
        Player previous = player.back();
        String blocked = PuzzleCommands.boundary(player, previous.room());
        if (previous != player && !blocked.isEmpty()) {
            return CommandResult.reply(player, blocked);
        }
        return CommandResult.reply(previous, previous == player
                ? "没有可返回的房间。" : previous.room().getLongDescription());
    }
}
