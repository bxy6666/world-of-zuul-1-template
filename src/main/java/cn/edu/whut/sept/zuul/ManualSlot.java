package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 绑定同一玩家的手动存档和显示偏好。槽位编号从 1 到 3，
 * 省略编号时由引擎使用一号槽，从而保留早期 {@code save} 和 {@code load} 的行为。
 * 临时游戏只使用内存，持久化会话由 {@link PositionStore} 提供实现。
 */
interface ManualSlot {
    /**
     * 记录手动快照。
     *
     * @param slot 手动档编号
     * @param player 玩家进度
     * @throws IOException 保存失败
     */
    void write(int slot, Player player) throws IOException;

    /**
     * 读取此前保存的手动快照。
     *
     * @param slot 手动档编号
     * @return 用户尚未保存时为空
     * @throws IOException 无法读取或无法还原
     */
    Optional<Player> read(int slot) throws IOException;

    /**
     * 获取该玩家的存档摘要与字号。
     *
     * @return 供界面展示的视图
     * @throws IOException 无法读取
     */
    SaveView view() throws IOException;

    /**
     * 修改本地玩家设置。
     *
     * @param size 已验证的字号
     * @throws IOException 设置写入失败
     */
    void setFontSize(int size) throws IOException;

    /**
     * 说明手动进度的保留范围。
     *
     * @return 面向玩家的提示
     */
    String scope();

    /** 临时模式只保留当前进程中的手动快照。 */
    final class Temporary implements ManualSlot {
        /** 当前会话各手动档的独立进度。 */
        private final Map<Integer, Player> saved = new HashMap<>();

        /** 各手动档的保存时间。 */
        private final Map<Integer, SaveView.Slot> entries = new HashMap<>();
        /** 仅当前会话有效的字号。 */
        private int size = 14;

        /** 创建空的临时存档。 */
        Temporary() {
        }

        /**
         * 将玩家快照和保存时间一并记入本局的指定槽位。
         *
         * @param slot 手动档编号，范围为 1 至 3
         * @param player 要在本局内保留的玩家进度
         */
        @Override
        public void write(int slot, Player player) {
            saved.put(slot, player);
            entries.put(slot, SaveView.Slot.of(slot, player, System.currentTimeMillis()));
        }

        /**
         * 从内存中取出指定槽位的最近一次快照。
         *
         * @param slot 本局手动档编号
         * @return 已保存的进度，槽位未使用时返回空结果
         */
        @Override
        public Optional<Player> read(int slot) {
            return Optional.ofNullable(saved.get(slot));
        }

        /**
         * 按槽位编号整理本局手动档，自动档保持为空。
         *
         * @return 包含当前字号和各槽位摘要的只读视图
         */
        @Override
        public SaveView view() {
            return SaveView.of(size, entries, "");
        }

        /**
         * 仅修改本次会话的显示字号。
         *
         * @param value 经引擎校验的字号
         */
        @Override
        public void setFontSize(int value) {
            size = value;
        }

        /**
         * 说明临时存档的有效期。
         *
         * @return 本局限制及跨次保存的启动提示
         */
        @Override
        public String scope() {
            return "仅本局有效，跨次启动请使用 --save";
        }
    }
}
