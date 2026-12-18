package cn.edu.whut.sept.zuul;

/** 需要访问当前会话计时器或存档的操作，命令本身不持有数据库连接。 */
public enum SessionAction implements GameCommand {
    /** 记录独立的手动进度。 */
    SAVE,
    /** 从手动进度恢复。 */
    LOAD,
    /** 查看当前或首次通关的成绩。 */
    STATS,
    /** 保存当前玩家的显示字号。 */
    FONT;

    @Override
    public CommandResult execute(Player player, Command command) {
        var args = command.arguments();
        String usage = switch (this) {
            case FONT -> args.size() == 1 && args.get(0).matches("1[468]") ? null : "font 14|16|18";
            case SAVE, LOAD -> args.isEmpty() || args.size() == 1 && args.get(0).matches("[123]")
                    ? null : command.word() + " [1-3]";
            case STATS -> args.isEmpty() ? null : "stats";
        };
        return usage == null ? new CommandResult(player, "", false, this)
                : CommandResult.reply(player, "Use: " + usage);
    }
}
