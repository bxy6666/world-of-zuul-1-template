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

/** 通过注册临时命令验证识别、执行和帮助列表共用同一份命令定义。 */
class CommandRegistryTest {
    /** 本用例独享的标准命令表，可在测试中追加命令。 */
    private final CommandRegistry registry = CommandRegistry.standard();
    /** 用于核对分派前后位置的起点。 */
    private final Room start = new Room("outside");

    /** 只注册一次 {@code echo} 即可识别、执行并显示帮助，新建的标准命令表不受影响。 */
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

    /** 注册重名命令失败后，原有 {@code quit} 仍能结束游戏。 */
    @Test
    void duplicateCannotOverrideQuit() {
        assertThrows(IllegalArgumentException.class, () -> registry.register("quit", new LookCommand()));
        assertTrue(registry.dispatch(new Player(start), new Command("quit", List.of())).finished());
    }

    /**
     * 拒绝解析器无法作为单个命令词读出的名称。
     *
     * @param name 缺失、为空或含分隔符的命令词
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "bad name", "tab\there"})
    void rejectsUnreachableNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> registry.register(name, new QuitCommand()));
    }

    /** 未知命令即使带有方向参数也只返回提示，玩家留在起点且游戏继续。 */
    @Test
    void unknownCommandDoesNotMoveOrFinish() {
        CommandResult result = registry.dispatch(new Player(start), new Command("missing", List.of("north")));
        assertSame(start, result.room());
        assertFalse(result.finished());
        assertEquals("I don't know what you mean...", result.message());
    }
}
