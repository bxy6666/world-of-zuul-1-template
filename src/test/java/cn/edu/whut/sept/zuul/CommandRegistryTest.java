package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandRegistryTest {
    private final CommandRegistry registry = CommandRegistry.standard();
    private final Room start = new Room("outside");

    @Test
    void oneRegistrationUpdatesRecognitionDispatchAndHelp() {
        registry.register("echo", (room, input) -> CommandResult.reply(room, input.getSecondWord()));
        assertTrue(registry.isCommand("echo"));
        assertEquals("hello", registry.dispatch(start, new Command("echo", "hello")).message());
        assertTrue(registry.dispatch(start, new Command("help", null)).message()
                .endsWith("go  quit  help  echo"));
        assertFalse(CommandRegistry.standard().isCommand("echo"));
    }

    @Test
    void duplicateCannotOverrideQuit() {
        assertThrows(IllegalArgumentException.class, () -> registry.register("quit", new GoCommand()));
        assertTrue(registry.dispatch(start, new Command("quit", null)).finished());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "bad name", "tab\there"})
    void rejectsUnreachableNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> registry.register(name, new GoCommand()));
    }

    @Test
    void unknownCommandDoesNotMoveOrFinish() {
        CommandResult result = registry.dispatch(start, new Command("missing", "north"));
        assertSame(start, result.room());
        assertFalse(result.finished());
        assertEquals("I don't know what you mean...", result.message());
    }
}
