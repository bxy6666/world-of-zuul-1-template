package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 无需创建顶层窗口，逐项对照桌面确认条件、按钮命令和引擎的实际行为。 */
class DesktopInputTest {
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
