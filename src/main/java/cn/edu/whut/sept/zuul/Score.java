package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 首次通关时保存的结算。后续自由探索不改写首次成绩。
 *
 * @param total 本局地图场景总数
 * @param explored 首次通关时探访的场景数
 * @param steps 成功移动与返回的次数
 * @param millis 仅计入已游玩会话的毫秒数
 * @param awards 已解锁的成就，按固定顺序展示
 */
public record Score(int explored, long steps, long millis, List<String> awards, int total) {
    /**
     * 固定成就清单和通关时的地图规模。
     *
     * <p>早期版本只支持十二场景的校园。反序列化旧成绩时，缺失的整数为零，
     * 应按旧地图补全，不能套用新游戏的地图规模。</p>
     *
     * @param total 场景总数，早期校园存档无此字段时为零
     * @param explored 探访数
     * @param steps 步数
     * @param millis 在线时长
     * @param awards 成就列表
     */
    public Score {
        awards = List.copyOf(awards);
        if (total == 0) {
            total = 12;
        }
        if (explored < 1 || explored > total || steps < 0 || millis < 0) {
            throw new IllegalArgumentException("无效结算记录");
        }
    }

    /**
     * 只按玩家已提交的事实计算成就，查询不产生奖励或副作用。
     *
     * @param player 当前玩家
     * @param millis 本次累计在线时间
     * @return 当前成绩
     */
    static Score of(Player player, long millis) {
        Journey path = player.journey();
        List<String> awards = new ArrayList<>();
        if (player.story().done().contains(Story.Flag.POWERED)) {
            awards.add("点亮校园");
        }
        if (player.story().done().contains(Story.Flag.AUTHORIZED)) {
            awards.add("档案解谜者");
        }
        if (player.inventory().enhanced()) {
            awards.add("饼干猎人");
        }
        int total = player.room().campus().size();
        if (path.visited().size() == total) {
            awards.add("校园全览");
        }
        if (player.story().done().contains(Story.Flag.RESTORED)) {
            awards.add("守夜人");
        }
        return new Score(path.visited().size(), path.steps(), millis, awards, total);
    }

    /**
     * 格式化本局探索率、步数、耗时和成就。
     *
     * @return 多行结算文本
     */
    String summary() {
        return String.join("\n",
                String.format(Locale.ROOT, "探索 %d/%d（%.1f%%） · %d 步", explored, total, explored * 100.0 / total, steps),
                String.format(Locale.ROOT, "耗时 %d 分 %02d 秒", millis / 60000, millis / 1000 % 60),
                "成就 · " + (awards.isEmpty() ? "尚未解锁" : String.join("、", awards)));
    }
}
