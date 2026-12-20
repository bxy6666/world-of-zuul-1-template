package cn.edu.whut.sept.zuul;

import java.util.random.RandomGenerator;

/** 沿当前房间的有向出口移动。 */
final class GoCommand implements GameCommand {
    /** 每局独立的随机序列。 */
    private final RandomGenerator random;

    /**
     * 配置传送落点选择器。
     *
     * @param random 本局随机源
     */
    GoCommand(RandomGenerator random) {
        this.random = random;
    }

    /**
     * 沿指定出口移动，遇到传送室时先抽取落点，再检查目标房间的门禁。
     *
     * @param player 移动前的玩家状态
     * @param command 仅接受一个方向参数的移动命令
     * @return 到达后的玩家和场景描述，移动受阻时保留原状态并说明原因
     */
    @Override
    public CommandResult execute(Player player, Command command) {
        if (command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Go where?");
        }
        if (command.arguments().size() != 1) {
            return CommandResult.reply(player, "Use: go <direction>");
        }
        Room next = player.room().getExit(command.arguments().get(0));
        if (next == null) {
            return CommandResult.reply(player, "There is no door!");
        }
        Room target = next.arrive(random);
        String blocked = PuzzleCommands.boundary(player, target);
        if (!blocked.isEmpty()) {
            return CommandResult.reply(player, blocked);
        }
        String notice = next.isPortal() ? next.title() + " → " + target.title() + "\n" : "";
        return CommandResult.reply(player.move(next, target), notice + target.getLongDescription());
    }
}
