package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 无需创建顶层窗口，逐项对照桌面确认条件、按钮命令和引擎的实际行为。 */
class DesktopInputTest {
    /**
     * 凡是引擎会执行的清空背包命令，桌面端都应先要求确认。
     *
     * @param line 使用不同空白符及参数大小写的清空命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"drop all", "drop\u3000ALL", "\tdrop \u3000\tAlL  ", "drop\u2003all"})
    void everyWhitespaceAcceptedByTheEngineAlsoRequiresConfirmation(String line) {
        GameEngine game = new GameEngine();
        game.execute("take lamp");
        game.execute("go south");
        assertEquals(2, game.execute("take wire").player().inventory().bag().size());

        assertTrue(CampusWindow.dropsAll(line));
        assertTrue(game.execute(line).player().inventory().bag().isEmpty());
    }

    /**
     * 单件丢弃和无效输入不会清空背包，也不应触发清空确认。
     *
     * @param line 不执行全量丢弃的输入
     */
    @ParameterizedTest
    @ValueSource(strings = {"drop", "DROP all", "drop lamp", "drop all now", "drop\u00a0all", "dropall", ""})
    void otherCommandsCannotTriggerTheClearBagPrompt(String line) {
        GameEngine game = new GameEngine();
        game.execute("take lamp");
        game.execute("go south");
        game.execute("take wire");

        assertFalse(CampusWindow.dropsAll(line));
        assertFalse(game.execute(line).player().inventory().bag().isEmpty());
    }

    /** 两列均未选中或同时选中时，界面不能推断出单件转移命令。 */
    @Test
    void clearedOrAmbiguousSelectionHasNoTransferOrUseCommand() {
        assertEquals("", InventoryDialog.transferCommand(null, null));
        assertEquals("", InventoryDialog.transferCommand(Inventory.COOKIE, Inventory.COOKIE));
        assertEquals("", InventoryDialog.action(null));
    }

    /** 按物品所在列区分拾取和丢弃，选中饼干可食用，选中笔记则无对应操作。 */
    @Test
    void onlyTheCurrentSelectionControlsTheNextCommand() {
        Item note = new Item("field note", "观察笔记", 30);
        assertEquals("take field note", InventoryDialog.transferCommand(note, null));
        assertEquals("drop cookie", InventoryDialog.transferCommand(null, Inventory.COOKIE));
        assertEquals("eat cookie", InventoryDialog.action(Inventory.COOKIE));
        assertEquals("", InventoryDialog.action(note));
    }

    /** 只有到站提示末尾的自动保存标记可隐藏，失败、手动存档、指令与多行详情必须保留。 */
    @Test
    void desktopPreservesExperimentOutputAndErrors() {
        assertEquals("到达 校园正门", CampusWindow.feedback("到达 校园正门 · 已保存"));
        GameEngine engine = new GameEngine();
        for (String input : new String[] {"help", "help back", "look", "look campus map", "items", "back",
                "take lamp", "go south", "take battery", "take wire", "drop all", "back list", "save 1"}) {
            String message = engine.execute(input).message();
            assertEquals(message, CampusWindow.feedback(message), input);
        }
        String failure = "Save failed. Action cancelled. 存档读写失败，进度未变。";
        assertEquals(failure, CampusWindow.feedback(failure));
        String guide = new Story(java.util.Set.of(), 0).briefing();
        assertEquals(guide, CampusWindow.feedback(guide));
    }
}
