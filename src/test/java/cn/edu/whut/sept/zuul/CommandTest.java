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
    /**
     * 模板的三个命令词在标准注册表中均可识别。
     *
     * @param word 模板中的命令词
     */
    @ParameterizedTest
    @ValueSource(strings = {"go", "help", "quit"})
    void recognizesOriginalCommands(String word) {
        assertTrue(CommandRegistry.standard().isCommand(word));
    }

    /**
     * 查询注册表时需传入完整、大小写一致的命令词。
     *
     * @param word 空值、大小写变体或附带其他字符的输入
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"GO", "go north", "quitter"})
    void rejectsAnythingExceptAnExactCommandWord(String word) {
        assertFalse(CommandRegistry.standard().isCommand(word));
    }

    /** 移动指令将命令词和方向分别保存在对应字段中。 */
    @Test
    void knownCommandKeepsItsArgument() {
        Command command = new Command("go", List.of("south"));

        assertFalse(command.isUnknown());
        assertEquals("go", command.word());
        assertIterableEquals(List.of("south"), command.arguments());
    }

    /** 无参数的帮助命令仍是已知命令。 */
    @Test
    void missingArgumentDoesNotMakeACommandUnknown() {
        Command command = new Command("help", List.of());

        assertFalse(command.isUnknown());
        assertTrue(command.arguments().isEmpty());
    }
}
