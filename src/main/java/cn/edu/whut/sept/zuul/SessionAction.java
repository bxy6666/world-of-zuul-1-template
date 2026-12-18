package cn.edu.whut.sept.zuul;

/** 需要访问当前会话计时器或存档的操作，命令本身不持有数据库连接。 */
public enum SessionAction implements GameCommand {
    /** 记录独立的手动进度。 */
    SAVE,
    /** 从手动进度恢复。 */
    LOAD,
    /** 查看当前或首次通关的成绩。 */
    STATS;

    @Override
    public CommandResult execute(Player player, Command command) {
        var args = command.arguments();
        boolean valid = args.isEmpty() || this != STATS && args.size() == 1 && args.get(0).matches("[123]");
        if (!valid) {
            String suffix = this == STATS ? "" : " [1-3]";
            return CommandResult.reply(player, "Use: " + command.word() + suffix);
        }
        return new CommandResult(player, "", false, this);
    }
}
