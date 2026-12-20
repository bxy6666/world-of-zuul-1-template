package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 错误参数在创建窗口或写入数据库之前就应被拒绝。 */
class SoloDesktopTest {
    /**
     * 拒绝空白姓名和含换行符或制表符的姓名。
     *
     * @param invalid 不可用于本地玩家身份的输入
     */
    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "小林\n小周", "小林\t"})
    void invalidNamesCannotOpenLocalSessions(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> SoloDesktop.open(invalid, Path.of("ignored.db")));
    }
}
