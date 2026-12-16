package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.stream.Collectors;

/** 查看房间和物品，不改变游戏状态。 */
final class LookCommand implements GameCommand {
    /** 创建无状态处理器。 */
    LookCommand() {
    }

    @Override
    public CommandResult execute(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: look");
        }
        Room room = player.room();
        return CommandResult.reply(player, room.title() + "\n" + room.getLongDescription()
                + "\n" + describe(player.inventory().in(room)));
    }

    /**
     * 列出全部物品并明确区分空集合。
     *
     * @param items 要显示的物品
     * @return 逐行列出的物品信息
     */
    static String describe(List<Item> items) {
        return items.isEmpty() ? "这里没有物品。" : items.stream()
                .map(Item::details).collect(Collectors.joining("\n"));
    }
}
