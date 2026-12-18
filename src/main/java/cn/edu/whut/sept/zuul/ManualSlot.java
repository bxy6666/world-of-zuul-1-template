package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** 与自动进度相互独立的手动存档。 */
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

        @Override
        public void write(int slot, Player player) {
            saved.put(slot, player);
            entries.put(slot, SaveView.Slot.of(slot, player, System.currentTimeMillis()));
        }

        @Override
        public Optional<Player> read(int slot) {
            return Optional.ofNullable(saved.get(slot));
        }

        @Override
        public SaveView view() {
            return SaveView.of(size, entries, "");
        }

        @Override
        public void setFontSize(int value) {
            size = value;
        }

        @Override
        public String scope() {
            return "仅本局有效，跨次启动请使用 --save";
        }
    }
}
