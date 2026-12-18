package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 桌面输入框和存档按钮使用相同的槽号。 */
class SaveInputTest {
    @Test
    void legacyAndNumberedSavesIdentifyTheSlotBeforeConfirmation() {
        assertEquals(1, CampusWindow.saveTarget("save"));
        assertEquals(2, CampusWindow.saveTarget(" save\t2 "));
        assertEquals(3, CampusWindow.saveTarget("save　3"));
    }

    @Test
    void readsAndInvalidCommandsDoNotAskForOverwrite() {
        for (String command : new String[] {"load", "save 0", "save 4", "save 1 2", "save x", "font 18"}) {
            assertEquals(0, CampusWindow.saveTarget(command), command);
        }
    }
}
