package cn.edu.whut.sept.zuul;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * 主线事实只记录一次。物品位置和是否持有仍由背包决定。
 *
 * @param done 已完成的调查和操作
 * @param hints 当前阶段已经请求的提示级别
 */
public record Story(Set<Flag> done, int hints) {
    /** 原子任务节点，支持先取得线索再恢复供电。 */
    public enum Flag {
        /** 实验室已确认故障。 */
        INVESTIGATED,
        /** 仓库门禁已解除。 */
        OPENED,
        /** 已读笔记。 */
        NOTE,
        /** 已核对馆藏。 */
        CATALOG,
        /** 已恢复供电。 */
        POWERED,
        /** 已取得控制权限。 */
        AUTHORIZED,
        /** 校园系统已恢复。 */
        RESTORED
    }

    /**
     * 冻结任务状态，确保无效存档不能跳过主线。
     *
     * @param done 已完成的任务
     * @param hints 可再次请求的提示级别
     */
    public Story {
        done = Set.copyOf(done);
        if (hints < 0 || hints > 2
                || done.contains(Flag.POWERED) && !done.containsAll(Set.of(Flag.INVESTIGATED, Flag.OPENED))
                || done.contains(Flag.AUTHORIZED) && !done.containsAll(Set.of(Flag.POWERED, Flag.NOTE, Flag.CATALOG))
                || done.contains(Flag.RESTORED) && !done.contains(Flag.AUTHORIZED)) {
            throw new IllegalArgumentException("任务前置条件不完整");
        }
    }

    /** 开始调查校园停电事件。 */
    Story() {
        this(Set.of(), 0);
    }

    /**
     * 首次完成节点时清除上一阶段的提示级别。
     *
     * @param flag 已完成节点
     * @return 新的任务记录
     */
    Story mark(Flag flag) {
        if (done.contains(flag)) {
            return this;
        }
        Set<Flag> next = EnumSet.noneOf(Flag.class);
        next.addAll(done);
        next.add(flag);
        return new Story(next, 0);
    }

    /**
     * 返回适合存档菜单和任务提示使用的短标题。
     *
     * @return 当前目标
     */
    String objective() {
        return guide().get(0);
    }

    /**
     * 供初次进入和重连时显示的目标。
     *
     * @return 任务简述与下一步
     */
    String briefing() {
        return "夜间广播｜" + objective() + " · quest 查看任务，hint 获取提示";
    }

    /**
     * 每个阶段给出目标、方向和操作三层信息。
     *
     * @return 按详细程度排列的三条信息
     */
    private List<String> guide() {
        if (!done.contains(Flag.INVESTIGATED)) {
            return List.of("校园停电，去实验室找值班员", "从正门向南走，到实验室询问值班员。",
                    "在正门输入 go south，到实验室后输入 talk。");
        }
        if (!done.contains(Flag.OPENED)) {
            return List.of("取门禁卡，打开地下仓库", "办公室在实验室东侧，仓库在酒吧南侧。",
                    "在办公室 take keycard，回到酒吧后 unlock warehouse。");
        }
        if (!done.contains(Flag.POWERED)) {
            return List.of("收集维修物资，恢复供电", "保险丝在仓库，工具箱在图书馆西侧的活动中心。",
                    "收好 fuse 和 toolkit，从办公室向东进配电室，输入 repair。");
        }
        if (!done.contains(Flag.NOTE)) {
            return List.of("查阅阶梯教室的实验笔记", "笔记记录了两次实验的编号。", "拿到 notebook 后输入 use notebook。");
        }
        if (!done.contains(Flag.CATALOG)) {
            return List.of("在图书馆核对馆藏", "从阶梯教室往北走。", "在图书馆输入 talk，记下管理员给出的顺序。");
        }
        if (!done.contains(Flag.AUTHORIZED)) {
            return List.of("解开数据中心密码", "图书馆东边是数据中心，回看两条线索。",
                    "按馆藏指定的顺序拼接两组编号，在数据中心输入 unlock 四位数字。");
        }
        if (!done.contains(Flag.RESTORED)) {
            return List.of("在中央控制室恢复系统", "中央控制室在数据中心南侧。", "进入控制室，输入 use console。");
        }
        return List.of("校园系统已恢复", "主线已完成，可以继续探索。", "使用 stats 回看通关结算。");
    }

    /**
     * 注册引导、对话和提示命令。
     *
     * @param commands 本局命令表
     */
    static void register(CommandRegistry commands) {
        commands.register("quest", Story::quest, "quest · 查看当前任务与线索");
        commands.register("talk", Story::talk, "talk · 询问当地人物");
        commands.register("hint", Story::hint, "hint · 重复输入可查看下一步操作");
    }

    /**
     * 查询个人任务，已经取得的线索可随时重读。
     *
     * @param player 当前玩家
     * @param command 无参数
     * @return 任务摘要
     */
    private static CommandResult quest(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: quest");
        }
        Story story = player.story();
        String text = "停电之夜 · " + story.objective() + "\n" + story.guide().get(1);
        if (story.done.contains(Flag.NOTE)) {
            text += "\n笔记 · 晨班 42，夜班 31。";
        }
        if (story.done.contains(Flag.CATALOG)) {
            text += "\n馆藏 · 夜班在前，晨班在后。";
        }
        return CommandResult.reply(player, text);
    }

    /**
     * 根据已完成的节点逐级显示提示。
     *
     * @param player 当前玩家
     * @param command 无参数
     * @return 提示内容
     */
    private static CommandResult hint(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: hint");
        }
        Story current = player.story();
        int level = Math.min(2, current.hints + 1);
        Story next = level == current.hints ? current : new Story(current.done, level);
        return player.advance(next, "提示 " + level + "/2 · " + current.guide().get(level));
    }

    /**
     * 通过当前位置选择对话对象，重复交谈不会重复完成任务。
     *
     * @param player 当前玩家
     * @param command 无参数
     * @return NPC 回应或无人提示
     */
    private static CommandResult talk(Player player, Command command) {
        if (!command.arguments().isEmpty()) {
            return CommandResult.reply(player, "Use: talk");
        }
        Story story = player.story();
        return switch (player.room().id()) {
            case "lab" -> player.advance(story.mark(Flag.INVESTIGATED), story.done.contains(Flag.POWERED)
                    ? "值班员 · 供电已恢复，去图书馆核对实验编号。"
                    : "值班员 · 停电前，保险丝熔断了。去东边的办公室拿门禁卡，酒吧有人知道物资在哪。");
            case "pub" -> CommandResult.reply(player, "店长 · 仓库就在南边，里面有保险丝。工具箱放在学生活动中心。");
            case "library" -> player.advance(story.mark(Flag.CATALOG),
                    "管理员 · 找到那页排班表了！夜班在前，晨班在后。把两组编号连起来。");
            case "outside" -> CommandResult.reply(player, story.briefing());
            default -> CommandResult.reply(player, "这里暂时无人应答。输入 quest 查看下一步。");
        };
    }
}
