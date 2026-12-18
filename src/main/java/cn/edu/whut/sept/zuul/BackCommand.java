package cn.edu.whut.sept.zuul;

import java.util.List;

/** 逐站核查返回路径，整条路线可通行才执行回退。 */
final class BackCommand implements GameCommand {
    /** 创建返回命令。 */
    BackCommand() {
    }

    @Override
    public CommandResult execute(Player player, Command command) {
        List<Room> history = player.history();
        if (command.arguments().equals(List.of("list"))) {
            return CommandResult.reply(player, preview(history));
        }
        int count = steps(command.arguments());
        if (count == 0) {
            return CommandResult.reply(player, "Use: back [正整数步数] 或 back list");
        }
        if (count > history.size()) {
            return CommandResult.reply(player, history.isEmpty() ? "没有可返回的房间。"
                    : "最多可返回 " + history.size() + " 步，输入 back list 查看路线。");
        }
        for (int step = 1; step <= count; step++) {
            Room stop = history.get(history.size() - step);
            String blocked = PuzzleCommands.boundary(player, stop);
            if (!blocked.isEmpty()) {
                return CommandResult.reply(player, blocked);
            }
        }
        Player next = player.back(count);
        String note = count == 1 ? "" : "已返回 " + count + " 步 · " + next.room().title() + "\n";
        return CommandResult.reply(next, note + next.room().getLongDescription());
    }

    /**
     * 解析返回步数。
     *
     * @param args 命令参数
     * @return 有效步数，参数无效时为零
     */
    private static int steps(List<String> args) {
        if (args.isEmpty()) {
            return 1;
        }
        if (args.size() != 1 || !args.get(0).matches("[1-9][0-9]{0,9}")) {
            return 0;
        }
        long count = Long.parseLong(args.get(0));
        return count > Integer.MAX_VALUE ? 0 : (int) count;
    }

    /**
     * 列出可选的步数和相应的地点。
     *
     * @param history 玩家移动历史
     * @return 对应命令与目的地
     */
    private static String preview(List<Room> history) {
        if (history.isEmpty()) {
            return "没有可返回的房间。";
        }
        StringBuilder result = new StringBuilder("返回路线 · 由近到远");
        for (int step = 1; step <= history.size(); step++) {
            result.append("\nback ").append(step).append(" · ").append(history.get(history.size() - step).title());
        }
        return result.toString();
    }
}
