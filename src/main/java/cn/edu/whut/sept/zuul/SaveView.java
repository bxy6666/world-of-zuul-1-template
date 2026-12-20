package cn.edu.whut.sept.zuul;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 存档菜单的只读视图。
 *
 * @param fontSize 玩家字号
 * @param auto 最近自动进度
 * @param slots 按编号排列的三个手动档
 * @param error 非空时提示数据异常，界面不得将不可读档当成空档
 */
public record SaveView(int fontSize, Slot auto, List<Slot> slots, String error) {
    /** 在读取端按系统时区显示保存时间。 */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * 固定列表内容。
     *
     * @param fontSize 字号
     * @param auto 自动档
     * @param slots 手动档
     * @param error 读取错误，正常时为空串
     */
    public SaveView {
        slots = List.copyOf(slots);
    }

    /**
     * 一份快照的展示信息。
     *
     * @param number 0 为自动档，1 至 3 为手动档
     * @param occupied 是否已使用
     * @param valid 槽位数据是否有效，损坏的存档仍应保留占用状态
     * @param room 中文地点
     * @param task 此档的任务目标
     * @param time 保存时间说明
     */
    public record Slot(int number, boolean occupied, boolean valid, String room, String task, String time) {
        /**
         * 从已验证的存档提取信息。
         *
         * @param number 编号
         * @param player 已解析的进度
         * @param timestamp 保存时的毫秒时间戳，旧档可能没有
         * @return 菜单中的一行
         */
        static Slot of(int number, Player player, Long timestamp) {
            String time = timestamp == null ? "早期存档"
                    : TIME.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
            return new Slot(number, true, true, player.room().title(), player.story().objective(), time);
        }
    }

    /**
     * 判断能否使用存档面板。自动档可读时，单个手动档损坏只会影响该槽位。
     *
     * @return 可否访问正常进度及显示设置
     */
    boolean available() {
        return error.isEmpty() || auto.occupied() && auto.valid();
    }

    /**
     * 判断是否可以对某个手动档进行操作。
     *
     * @param number 槽位编号 1 到 3
     * @return 摘要查询成功且目标槽位未损坏时为真
     */
    boolean usable(int number) {
        return available() && slots.get(number - 1).valid();
    }

    /**
     * 填充没有存档的槽位，保证编号顺序。
     *
     * @param size 字号
     * @param entries 已占用的档位
     * @param error 空串或异常信息
     * @return 固定的四条记录
     */
    static SaveView of(int size, Map<Integer, Slot> entries, String error) {
        List<Slot> rows = java.util.stream.IntStream.rangeClosed(0, 3)
                .mapToObj(i -> entries.getOrDefault(i, new Slot(i, false, true, "", "", ""))).toList();
        return new SaveView(size, rows.get(0), rows.subList(1, 4), error);
    }

    /**
     * 将同一份桌面摘要转成控制台文本。临时模式没有自动档，不能暗示跨次可读。
     * 数据库整体不可用时只显示错误，避免把查询失败后补齐的占位行显示为空槽。
     * 单个手动档损坏时仍列出其余可用进度。
     *
     * @param scope 当前模式的保存范围
     * @return 玩家可读的进度和异常信息
     */
    String summary(String scope) {
        if (!available()) {
            return error;
        }
        StringBuilder text = new StringBuilder("存档 · ").append(scope).append(" · 字号 ").append(fontSize);
        if (auto.occupied()) {
            text.append("\n自动档 · ").append(describe(auto));
        }
        for (Slot slot : slots) {
            text.append("\n手动档 ").append(slot.number()).append(" · ").append(describe(slot));
        }
        if (!error.isEmpty()) {
            text.append("\n").append(error);
        }
        return text.toString();
    }

    /**
     * 区分空位、损坏记录和可恢复的进度。
     *
     * @param slot 单个槽位
     * @return 对应的状态或进度说明
     */
    private static String describe(Slot slot) {
        if (!slot.valid()) {
            return "无法读取，原数据已保留";
        }
        if (!slot.occupied()) {
            return "空";
        }
        return slot.room() + " · " + slot.task() + " · " + slot.time();
    }
}
