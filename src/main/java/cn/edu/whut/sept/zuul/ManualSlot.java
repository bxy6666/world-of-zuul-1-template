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
     * 说明手动进度的保留范围。
     *
     * @return 面向玩家的提示
     */
    String scope();

    /** 临时模式只保留当前进程中的手动快照。 */
    final class Temporary implements ManualSlot {
        /** 当前会话各手动档的独立进度。 */
        private final Map<Integer, Player> saved = new HashMap<>();

        /** 创建空的临时存档。 */
        Temporary() {
        }

        @Override
        public void write(int slot, Player player) {
            saved.put(slot, player);
        }

        @Override
        public Optional<Player> read(int slot) {
            return Optional.ofNullable(saved.get(slot));
        }

        @Override
        public String scope() {
            return "仅本局有效，跨次启动请使用 --save";
        }
    }
}
