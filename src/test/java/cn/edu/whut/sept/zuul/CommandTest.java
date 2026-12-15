package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
        Command command = new Command("go", List.of("south"));

        assertFalse(command.isUnknown());
        assertEquals("go", command.word());
        assertIterableEquals(List.of("south"), command.arguments());
    }

    @Test
    void missingArgumentDoesNotMakeACommandUnknown() {
        Command command = new Command("help", List.of());

        assertFalse(command.isUnknown());
        assertTrue(command.arguments().isEmpty());
    }
}
