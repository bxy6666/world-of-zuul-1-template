package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 直接向引擎提供命令，覆盖不经控制台的调用场景。 */
class GameEngineTest {
    /** 用新注册的命令检查中文多参数解析，并核对未知命令仍保留只读参数列表。 */
    @Test
    void acceptsMultipleArgumentsWithoutTruncatingChineseText() {
        CommandRegistry commands = CommandRegistry.standard();
        commands.register("say", (room, command) -> CommandResult.reply(room,
                String.join(" ", command.arguments())));
        GameEngine engine = new GameEngine(new Room("outside"), commands);
        assertEquals("请 到 实验室", engine.execute("  say\t请  到　实验室 ").message());
        Command unknown = new Parser(commands).parse("unknown north south");
        assertTrue(unknown.isUnknown());
        assertEquals(List.of("north", "south"), unknown.arguments());
        assertThrows(UnsupportedOperationException.class, () -> unknown.arguments().clear());
    }

    /**
     * 无效请求应给出提示，保持玩家位置与会话状态。
     *
     * @param input 空输入、未知命令、错误参数或不可用方向
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t ", "dance", "go", "go north", "go south extra", "quit now", "help more"})
    void invalidInputPreservesState(String input) {
        GameEngine engine = new GameEngine();
        GameState start = engine.state();
        CommandResult result = engine.execute(input);
        assertFalse(result.message().isBlank());
        assertEquals(start, engine.state());
        assertSame(start.room(), result.room());
        assertFalse(result.finished());
    }

    /** 退出后本局不再执行移动，另一局仍能独立行进。 */
    @Test
    void quitIsTerminalAndOtherSessionsRemainPlayable() {
        GameEngine first = new GameEngine();
        GameEngine second = new GameEngine();
        assertTrue(first.execute("quit").finished());
        GameState finished = first.state();
        assertTrue(first.execute("go south").finished());
        assertEquals(finished, first.state());
        assertFalse(second.execute("go south").finished());
        assertNotEquals(first.state().room().getShortDescription(), second.state().room().getShortDescription());
    }
}
