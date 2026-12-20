package cn.edu.whut.sept.zuul;

/** 需要访问当前会话计时器或存档的操作，命令本身不持有数据库连接。 */
public enum SessionAction implements GameCommand {
    /** 记录独立的手动进度。 */
    SAVE,
    /** 只查看存档槽位，不触发写入。 */
    LIST,
    /** 从手动进度恢复。 */
    LOAD,
    /** 查看当前或首次通关的成绩。 */
    STATS,
    /** 保存当前玩家的显示字号。 */
    FONT;

    /**
     * 将解析器保留的参数转换为会话操作。只有单个小写 {@code list} 才选择列表，
     * 其余参数仍按原有槽号或字号规则检查。
     *
     * @param player 当前玩家，参数检查不改变其状态
     * @param command 注册表已经识别的会话命令
     * @return 可交给引擎的操作请求，参数无效时直接返回用法
     */
    @Override
    public CommandResult execute(Player player, Command command) {
        var args = command.arguments();
        SessionAction action = this == SAVE && args.size() == 1 && "list".equals(args.get(0)) ? LIST : this;
        String usage = switch (action) {
            case LIST -> null;
            case FONT -> args.size() == 1 && args.get(0).matches("1[468]") ? null : "font 14|16|18";
            case SAVE, LOAD -> args.isEmpty() || args.size() == 1 && args.get(0).matches("[123]")
                    ? null : command.word() + " [1-3]" + (this == SAVE ? " 或 save list" : "");
            case STATS -> args.isEmpty() ? null : "stats";
        };
        return usage == null ? new CommandResult(player, "", false, action)
                : CommandResult.reply(player, "Use: " + usage);
    }
}
