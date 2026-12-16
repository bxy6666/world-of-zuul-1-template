package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandRegistryTest {
    private final CommandRegistry registry = CommandRegistry.standard();
    private final Room start = new Room("outside");

    @Test
    void oneRegistrationUpdatesRecognitionDispatchAndHelp() {
        registry.register("echo", (player, input) -> CommandResult.reply(player, input.arguments().get(0)));
        assertTrue(registry.isCommand("echo"));
        assertEquals("hello", registry.dispatch(new Player(start), new Command("echo", List.of("hello"))).message());
        assertTrue(registry.dispatch(new Player(start), new Command("help", List.of())).message()
                .endsWith(registry.names()));
        assertTrue(registry.names().endsWith("  echo"));
        assertFalse(CommandRegistry.standard().isCommand("echo"));
    }

    @Test
    void duplicateCannotOverrideQuit() {
        assertThrows(IllegalArgumentException.class, () -> registry.register("quit", new LookCommand()));
        assertTrue(registry.dispatch(new Player(start), new Command("quit", List.of())).finished());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "bad name", "tab\there"})
    void rejectsUnreachableNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> registry.register(name, new QuitCommand()));
    }

    @Test
    void unknownCommandDoesNotMoveOrFinish() {
        CommandResult result = registry.dispatch(new Player(start), new Command("missing", List.of("north")));
        assertSame(start, result.room());
        assertFalse(result.finished());
        assertEquals("I don't know what you mean...", result.message());
    }
}
