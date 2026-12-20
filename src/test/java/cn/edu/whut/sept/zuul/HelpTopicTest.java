package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 确认帮助与分派共享同一次注册，查询本身不触发命令。 */
class HelpTopicTest {
    /** 用于检查运行时新增帮助主题的命令表。 */
    private final CommandRegistry registry = CommandRegistry.standard();
    /** 与测试共用命令表的会话，用于检查查询的副作用。 */
    private final GameEngine engine = new GameEngine(new Room("outside"), registry);

    /** 逐一查询标准命令的帮助，确认玩家状态不变且查询退出命令不会结束游戏。 */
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

    /** 动态添加的用法可立即查询，重复注册不覆盖原说明，查询也不会执行命令。 */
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

    /** 拒绝空白说明，未知主题和多余参数不能改变命令表或结束会话。 */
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
