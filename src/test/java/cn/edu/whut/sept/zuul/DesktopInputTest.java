package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 无需创建顶层窗口，逐项对照桌面确认条件、按钮命令和引擎的实际行为。 */
class DesktopInputTest {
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

    @Test
    void clearedOrAmbiguousSelectionHasNoTransferOrUseCommand() {
        assertEquals("", InventoryDialog.transferCommand(null, null));
        assertEquals("", InventoryDialog.transferCommand(Inventory.COOKIE, Inventory.COOKIE));
        assertEquals("", InventoryDialog.action(null));
    }

    @Test
    void onlyTheCurrentSelectionControlsTheNextCommand() {
        Item note = new Item("field note", "观察笔记", 30);
        assertEquals("take field note", InventoryDialog.transferCommand(note, null));
        assertEquals("drop cookie", InventoryDialog.transferCommand(null, Inventory.COOKIE));
        assertEquals("eat cookie", InventoryDialog.action(Inventory.COOKIE));
        assertEquals("", InventoryDialog.action(note));
    }
}
