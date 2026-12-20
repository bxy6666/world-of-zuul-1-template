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
