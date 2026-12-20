package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;

/** 背包行为只提交完整的新快照，错误输入不会改变背包或房间。 */
final class InventoryCommands {
    /** 工具类不创建实例。 */
    private InventoryCommands() {
    }

    /**
     * 注册物品相关命令。
     *
     * @param registry 本局命令注册表
     */
    static void register(CommandRegistry registry) {
        registry.register("take", InventoryCommands::take, "take <物品名> · 例如 take campus map");
        registry.register("drop", InventoryCommands::drop, "drop <物品名> 或 drop all · 放下单件或全部物品");
        registry.register("items", InventoryCommands::items, "items · 查看地面、背包和总重量");
        registry.register("eat", InventoryCommands::eat, "eat cookie · 吃掉背包里的魔法饼干，提升负重");
    }

    /**
     * 从当前房间拾取一件同名物品。
     *
     * @param player 玩家
     * @param command 物品名可以包含空格
     * @return 拾取结果
     */
    private static CommandResult take(Player player, Command command) {
        if (command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: take <item>");
        }
        String name = String.join(" ", command.arguments());
        Inventory inventory = player.inventory();
        List<Item> ground = new ArrayList<>(inventory.in(player.room()));
        Item item = ground.stream().filter(entry -> entry.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (item == null) {
            return CommandResult.reply(player, "房间里没有 " + name + "。");
        }
        // 桌面预览可能早于本次操作，按当前玩家的最新背包再次核对，再同时更新两份清单。
        long extra = inventory.preview(item).excess();
        if (extra > 0) {
            return CommandResult.reply(player, "超出负重上限 " + extra + " g，未拾取 " + item.name() + "。");
        }
        List<Item> carried = new ArrayList<>(inventory.bag());
        ground.remove(item);
        carried.add(item);
        return player.update(inventory.transfer(player.room(), ground, carried), "已拾取 " + item.details());
    }

    /**
     * 放下一件同名物品或清空背包，物品留在玩家当前位置。
     *
     * @param player 玩家
     * @param command 物品名或 all
     * @return 丢弃结果
     */
    private static CommandResult drop(Player player, Command command) {
        if (command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: drop <item|all>");
        }
        String name = String.join(" ", command.arguments());
        Inventory inventory = player.inventory();
        List<Item> carried = new ArrayList<>(inventory.bag());
        if (carried.isEmpty()) {
            return CommandResult.reply(player, "背包为空。");
        }
        List<Item> ground = new ArrayList<>(inventory.in(player.room()));
        String dropped;
        if ("all".equalsIgnoreCase(name)) {
            dropped = "全部 " + carried.size() + " 件物品";
            ground.addAll(carried);
            carried.clear();
        } else {
            Item item = carried.stream().filter(entry -> entry.name().equalsIgnoreCase(name)).findFirst().orElse(null);
            if (item == null) {
                return CommandResult.reply(player, "背包里没有 " + name + "。");
            }
            dropped = item.name();
            ground.add(item);
            carried.remove(item);
        }
        return player.update(inventory.transfer(player.room(), ground, carried),
                "已放下 " + dropped + "。可用 recover 物品名找回误放的任务物品。");
    }

    /**
     * 显示两份明细和重量。
     *
     * @param player 玩家
     * @param command 无参数
     * @return 当前房间和背包的清单
     */
    private static CommandResult items(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: items");
        }
        Inventory inventory = player.inventory();
        List<Item> ground = inventory.in(player.room());
        List<Item> bag = inventory.bag();
        return CommandResult.reply(player, "房间合计 " + Inventory.weight(ground) + " g\n"
                + LookCommand.describe(ground) + "\n背包 " + Inventory.weight(bag) + " / "
                + inventory.capacity() + " g\n" + (bag.isEmpty() ? "背包为空。" : LookCommand.describe(bag)));
    }

    /**
     * 只有已携带的魔法饼干可以增加负重上限。
     *
     * @param player 玩家
     * @param command 参数为 cookie
     * @return 消耗结果
     */
    private static CommandResult eat(Player player, Command command) {
        if (!command.arguments().equals(List.of("cookie"))) {
            return CommandResult.reply(player, "Use: eat cookie");
        }
        Inventory next = player.inventory().eat();
        return next == player.inventory() ? CommandResult.reply(player, "背包里没有魔法饼干。")
                : player.update(next, "已吃掉魔法饼干，负重上限增至 " + next.capacity() + " g。");
    }
}
