package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.stream.Collectors;

/** 查看房间和物品，不改变游戏状态。 */
final class LookCommand implements GameCommand {
    /** 创建无状态处理器。 */
    LookCommand() {
    }

    /**
     * 无参数时观察整间房。指定名称时按原顺序还原多词名称，同名时优先展示地面物品，
     * 使负重预览与下一条 {@code take} 命令的目标一致。
     *
     * @param player 当前玩家，提供所在房间、背包和剩余负重
     * @param command 可附带物品名称的观察命令
     * @return 房间清单、目标物品详情或未找到物品的提示，玩家状态保持不变
     */
    @Override
    public CommandResult execute(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            String name = String.join(" ", command.arguments());
            InventoryView view = InventoryView.of(player);
            for (boolean carried : List.of(false, true)) {
                for (Item item : carried ? view.carried() : view.ground()) {
                    if (item.name().equalsIgnoreCase(name)) {
                        return CommandResult.reply(player, (carried ? "背包 · " : "地面 · ")
                                + item.details() + "\n" + view.describe(item, carried));
                    }
                }
            }
            return CommandResult.reply(player, "这里和背包里都没有 " + name + "。");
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
