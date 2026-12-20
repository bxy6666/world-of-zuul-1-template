package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 确认帮助与分派共享同一次注册，查询本身不触发命令。 */
class HelpTopicTest {
    private final CommandRegistry registry = CommandRegistry.standard();
    private final GameEngine engine = new GameEngine(new Room("outside"), registry);

    @Test
    void everyStandardCommandHasAReadOnlyTopic() {
        Player original = engine.state().player();
        for (String word : registry.names().split("  ")) {
            CommandResult answer = engine.execute("help　" + word);
            assertTrue(answer.message().startsWith(word + " "), word);
            assertFalse(answer.finished());
            assertSame(original, answer.player());
        }
        assertTrue(engine.execute("help back").message().contains("back list"));
        assertTrue(engine.execute("help save").message().contains("1-3"));
        assertTrue(engine.execute("help").message().endsWith(registry.names()));
    }

    @Test
    void lateRegistrationCanProvideUsageWithoutInvokingTheHandler() {
        GameCommand unexpected = (player, input) -> {
            throw new AssertionError("help must not run a command");
        };
        registry.register("echo", unexpected, "echo <文字>");
        assertEquals("echo <文字>", engine.execute("help echo").message());
        assertThrows(IllegalArgumentException.class, () -> registry.register("echo", unexpected, "changed"));
        assertEquals("echo <文字>", engine.execute("help echo").message());
        registry.register("custom", unexpected);
        assertEquals("custom", engine.execute("help custom").message());
    }

    @Test
    void malformedTopicsNeverRegisterOrRunAnything() {
        String names = registry.names();
        assertThrows(IllegalArgumentException.class, () -> registry.register("x", new QuitCommand(), "　"));
        assertThrows(IllegalArgumentException.class, () -> registry.register("y", new QuitCommand(), null));
        assertTrue(engine.execute("help UNKNOWN").message().contains("未知命令"));
        assertEquals(engine.execute("help help").message(), engine.execute("help quit now").message());
        assertEquals(names, registry.names());
        assertFalse(engine.state().finished());
    }
}
