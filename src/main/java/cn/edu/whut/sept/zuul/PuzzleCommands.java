package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.Story.Flag.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 校园停电事件中的门禁、馆藏和维修规则。 */
final class PuzzleCommands {
    /** 关键物品的初始位置，只有离开原处的物品才可找回。 */
    private static final Map<String, String> ORIGINS = Map.of(
            "keycard", "office", "fuse", "warehouse", "toolkit", "activity", "notebook", "theater");

    /**
     * 找出被放在其他地点的任务物品。
     *
     * @param player 当前玩家
     * @return 不含原位和脚下物品的清单
     */
    static List<Item> misplaced(Player player) {
        return player.inventory().floors().entrySet().stream()
                .filter(entry -> !entry.getKey().equals(player.room().id()))
                .flatMap(entry -> entry.getValue().stream().filter(item -> ORIGINS.containsKey(item.name())
                        && !entry.getKey().equals(ORIGINS.get(item.name()))))
                .toList();
    }

    /** 注册静态处理器，无需创建实例。 */
    private PuzzleCommands() {
    }

    /**
     * 把解谜操作添加到本局命令表。
     *
     * @param registry 命令表
     */
    static void register(CommandRegistry registry) {
        registry.register("unlock", PuzzleCommands::unlock, "unlock warehouse 或 unlock <四位数字> · 打开门禁");
        registry.register("use", PuzzleCommands::use, "use keycard | notebook | toolkit | console · 使用物品或设备");
        registry.register("repair", PuzzleCommands::repair, "repair · 在配电室使用工具箱和保险丝");
        registry.register("recover", PuzzleCommands::recover, "recover keycard | fuse | toolkit | notebook · 找回遗落的任务物品");
    }

    /**
     * 检查最终落点，普通移动、返回和传送共用同一套条件。
     *
     * @param player 当前玩家
     * @param room 希望进入的地点
     * @return 拒绝原因，空串表示可以进入
     */
    static String boundary(Player player, Room room) {
        return boundary(player.story().done(), room.id());
    }

    /**
     * 地图预览与引擎共用门禁条件。预览只接受任务标记和目标标识。
     *
     * @param flags 已完成的任务节点
     * @param destination 目标房间标识
     * @return 进入限制，没有门禁时返回空串
     */
    static String boundary(Set<Story.Flag> flags, String destination) {
        return switch (destination) {
            case "warehouse" -> flags.contains(OPENED) ? "" : "仓库已锁。带门禁卡到酒吧，输入 unlock warehouse。";
            case "data" -> flags.contains(POWERED) ? "" : "数据中心停电，请先修复配电室。";
            case "control" -> flags.contains(AUTHORIZED) ? "" : "控制室尚未授权。请在数据中心解开密码。";
            default -> "";
        };
    }

    /**
     * 检查背包中是否有指定道具。
     *
     * @param player 当前玩家
     * @param name 道具名
     * @return 是否持有
     */
    private static boolean carrying(Player player, String name) {
        return player.inventory().bag().stream().anyMatch(item -> item.name().equals(name));
    }

    /**
     * 依所在场景选择门禁或数据中心终端。
     *
     * @param player 当前玩家
     * @param command warehouse 或四位数字
     * @return 解锁结果
     */
    private static CommandResult unlock(Player player, Command command) {
        if (command.arguments().equals(List.of("warehouse"))) {
            return warehouse(player);
        }
        if (command.arguments().size() != 1 || !command.arguments().get(0).matches("[0-9]{4}")) {
            return CommandResult.reply(player, "Use: unlock warehouse | unlock <code>");
        }
        if (!player.room().id().equals("data")) {
            return CommandResult.reply(player, "请到数据中心的终端输入密码。");
        }
        Story story = player.story();
        if (story.done().contains(AUTHORIZED)) {
            return CommandResult.reply(player, "已取得控制权限，向南进入中央控制室。");
        }
        if (!story.done().contains(POWERED)) {
            return CommandResult.reply(player, "终端尚未通电。");
        }
        if (!story.done().contains(NOTE) || !story.done().contains(CATALOG)) {
            return CommandResult.reply(player, "还需要实验笔记和图书馆的排班线索。");
        }
        if (!command.arguments().get(0).equals("3142")) {
            return CommandResult.reply(player, "密码错误。输入 quest 核对顺序后再试。");
        }
        return player.advance(story.mark(AUTHORIZED), "密码正确，已取得控制权限。向南进入中央控制室。");
    }

    /**
     * 从酒吧一侧刷卡打开仓库。开门后不再需要随身携带门禁卡。
     *
     * @param player 当前玩家
     * @return 门禁反馈
     */
    private static CommandResult warehouse(Player player) {
        if (!player.room().id().equals("pub")) {
            return CommandResult.reply(player, "仓库入口在酒吧南侧，请在酒吧刷卡。");
        }
        if (player.story().done().contains(OPENED)) {
            return CommandResult.reply(player, "仓库已经打开。");
        }
        if (!carrying(player, "keycard")) {
            return CommandResult.reply(player, "需要办公室的门禁卡。遗失时输入 recover keycard。");
        }
        return player.advance(player.story().mark(OPENED), "门禁已解除，向南进入地下仓库。");
    }

    /**
     * 使用指定道具。阅读笔记时把可重读的线索记入任务。
     *
     * @param player 当前玩家
     * @param command 道具名
     * @return 操作结果
     */
    private static CommandResult use(Player player, Command command) {
        return switch (String.join(" ", command.arguments())) {
            case "console" -> console(player);
            case "keycard" -> warehouse(player);
            case "toolkit" -> repair(player, new Command("repair", List.of()));
            case "notebook" -> carrying(player, "notebook")
                    ? player.advance(player.story().mark(NOTE), "实验笔记 · 晨班 42，夜班 31。去图书馆确认顺序。")
                    : CommandResult.reply(player, "请先拿到实验笔记。遗失时输入 recover notebook。");
            default -> CommandResult.reply(player, "Use: use keycard | use notebook | use toolkit | use console");
        };
    }

    /**
     * 核对控制室地点和完整授权链。首次成绩由游戏引擎在提交前确定。
     *
     * @param player 当前玩家
     * @return 结局或未完成的提示
     */
    private static CommandResult console(Player player) {
        if (!player.room().id().equals("control") || !player.story().done().contains(AUTHORIZED)) {
            return CommandResult.reply(player, "请先取得权限，再到中央控制室使用终端。");
        }
        if (player.story().done().contains(RESTORED)) {
            return CommandResult.reply(player, "系统已恢复。输入 stats 回看通关结算。");
        }
        return player.advance(player.story().mark(RESTORED),
                "通关 · 校园的灯一排排亮了起来。\n广播里传来值班员的声音：“系统恢复了，辛苦了！”");
    }

    /**
     * 仅在条件齐全时装入保险丝。维修物品与供电状态在同一快照内提交。
     *
     * @param player 当前玩家
     * @param command 无参数
     * @return 维修反馈
     */
    private static CommandResult repair(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: repair");
        }
        if (!player.room().id().equals("power")) {
            return CommandResult.reply(player, "请在配电室维修。");
        }
        Story story = player.story();
        if (story.done().contains(POWERED)) {
            return CommandResult.reply(player, "供电已经恢复，无需重复维修。");
        }
        if (!story.done().contains(INVESTIGATED)) {
            return CommandResult.reply(player, "请先向实验室值班员了解故障。");
        }
        List<String> missing = new ArrayList<>();
        if (!carrying(player, "toolkit")) {
            missing.add("工具箱 toolkit");
        }
        if (!carrying(player, "fuse")) {
            missing.add("保险丝 fuse");
        }
        if (!missing.isEmpty()) {
            return CommandResult.reply(player, "还缺少" + String.join("、", missing) + "。输入 hint 查看提示。");
        }
        if (!story.done().contains(OPENED)) {
            return CommandResult.reply(player, "请先刷卡打开仓库并核对物资。");
        }
        Inventory inventory = player.inventory();
        List<Item> remaining = new ArrayList<>(inventory.bag());
        Item fuse = remaining.stream().filter(item -> item.name().equals("fuse")).findFirst().orElseThrow();
        remaining.remove(fuse);
        Inventory next = new Inventory(remaining, inventory.floors(), inventory.enhanced());
        return CommandResult.reply(new Player(player.name(), player.room(), player.history(), next,
                player.journey(), story.mark(POWERED)),
                "保险丝已更换，校园恢复供电。工具箱已收回，请前往数据中心。");
    }

    /**
     * 将误放在其他地点的单件关键物品移到脚下，不复制、凭空生成或跳过门禁。
     *
     * @param player 当前玩家
     * @param command 关键物品名
     * @return 明确说明原处、背包或回收结果
     */
    private static CommandResult recover(Player player, Command command) {
        String name = String.join(" ", command.arguments());
        if (!ORIGINS.containsKey(name)) {
            return CommandResult.reply(player, "Use: recover keycard | fuse | toolkit | notebook");
        }
        if (carrying(player, name)) {
            return CommandResult.reply(player, name + " 就在背包里。");
        }
        if (name.equals("fuse") && player.story().done().contains(POWERED)) {
            return CommandResult.reply(player, "保险丝已经装入配电设备。");
        }
        Inventory inventory = player.inventory();
        if (inventory.in(player.room()).stream().anyMatch(item -> name.equals(item.name()))) {
            return CommandResult.reply(player, "就在这里，输入 take " + name + "。");
        }
        for (var entry : inventory.floors().entrySet()) {
            if (entry.getKey().equals(ORIGINS.get(name))) {
                continue;
            }
            for (Item item : entry.getValue()) {
                if (name.equals(item.name())) {
                    var floors = new HashMap<>(inventory.floors());
                    List<Item> from = new ArrayList<>(entry.getValue());
                    from.remove(item);
                    floors.put(entry.getKey(), from);
                    List<Item> ground = new ArrayList<>(inventory.in(player.room()));
                    ground.add(item);
                    floors.put(player.room().id(), ground);
                    return player.update(new Inventory(inventory.bag(), floors, inventory.enhanced()),
                            "已找回 " + name + "，输入 take " + name + " 拾取。");
                }
            }
        }
        return CommandResult.reply(player, "请回物品原处领取 " + name + "。");
    }
}
