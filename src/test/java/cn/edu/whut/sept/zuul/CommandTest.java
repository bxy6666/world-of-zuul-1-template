package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 将命令词的合法性与命令对象保存的参数分开验证。 */
class CommandTest {
    @ParameterizedTest
    @ValueSource(strings = {"go", "help", "quit"})
    void recognizesOriginalCommands(String word) {
        assertTrue(CommandRegistry.standard().isCommand(word));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"GO", "go north", "quitter"})
    void rejectsAnythingExceptAnExactCommandWord(String word) {
        assertFalse(CommandRegistry.standard().isCommand(word));
    }

    @Test
    void knownCommandKeepsItsArgument() {
        Command command = new Command("go", "south");

        assertFalse(command.isUnknown());
        assertEquals("go", command.getCommandWord());
        assertTrue(command.hasSecondWord());
        assertEquals("south", command.getSecondWord());
    }

    @Test
    void missingArgumentDoesNotMakeACommandUnknown() {
        Command command = new Command("help", null);

        assertFalse(command.isUnknown());
        assertFalse(command.hasSecondWord());
        assertNull(command.getSecondWord());
    }
}
