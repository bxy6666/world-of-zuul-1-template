package cn.edu.whut.sept.zuul;

/** 按请求时的注册表生成帮助，后注册的命令自动可见。 */
final class HelpCommand implements GameCommand {
    /** 当前游戏的命令表。 */
    private final CommandRegistry registry;

    /**
     * 保存实时注册表的引用。
     *
     * @param registry 当前游戏的注册表
     */
    HelpCommand(CommandRegistry registry) {
        this.registry = registry;
    }

    /**
     * 无参数时保留模板的帮助格式。单个参数是查询主题，多余参数只提示用法。
     *
     * @param player 提交查询的玩家
     * @param command 已解析的帮助命令
     * @return 保留当前玩家和游戏状态的文本反馈
     */
    @Override
    public CommandResult execute(Player player, Command command) {
        if (command.arguments().size() == 1) {
            return CommandResult.reply(player, registry.usage(command.arguments().get(0)));
        }
        if (command.arguments().size() > 1) {
            return CommandResult.reply(player, registry.usage("help"));
        }
        return CommandResult.reply(player, "You are lost. You are alone. You wander\n"
                + "around at the university.\n\nYour command words are:\n" + registry.names());
    }
}
