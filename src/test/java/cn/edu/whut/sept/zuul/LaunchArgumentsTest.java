package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** 从独立 JVM 核对命令行的退出状态、输出通道和文件副作用。 */
class LaunchArgumentsTest {
    /** 含中文、空格和井号的相对路径，用于检查命令行与数据库路径的传递。 */
    private static final String FILE = "游戏 进度/校园 #1.db";

    /**
     * 帮助模式列出所有入口后正常退出，不在工作目录创建存档。
     *
     * @param dir 存放子进程工作目录和重定向文件的临时目录
     * @throws Exception 运行子进程或检查目录失败
     */
    @Test
    void helpExitsNormallyWithoutCreatingAStore(@TempDir Path dir) throws Exception {
        Result result = run(dir, "--help");
        assertEquals(0, result.status(), result.error());
        for (String option : List.of("--help", "--version", "--solo", "--save", "--demo", "--server", "--desktop")) {
            assertTrue(result.output().contains(option), result.output());
        }
        assertFalse(result.error().contains("启动参数错误"), result.error());
        assertEmptyDirectory(dir.resolve("校园 测试"));
    }

    /**
     * 直接运行未打包的类时只显示开发版标识，不能创建数据库或开始游戏。
     *
     * @param dir 子进程的独立工作目录与输出文件所在位置
     * @throws Exception 启动进程或检查工作目录失败
     */
    @Test
    void versionQueryDoesNotStartAGame(@TempDir Path dir) throws Exception {
        Result result = run(dir, "--version");
        assertEquals(0, result.status(), result.error());
        assertEquals("World of Zuul 开发版", result.output().strip());
        assertFalse(result.error().contains("启动参数错误"), result.error());
        assertEmptyDirectory(dir.resolve("校园 测试"));
    }

    /**
     * 按命令行规则组织无效参数，包括服务端与客户端不同的端口下限。
     *
     * @return 预期诊断片段与对应的参数列表
     */
    static Stream<Arguments> invalidOptions() {
        return Stream.of(
                Arguments.of("未知模式", List.of("--unknown")),
                Arguments.of("参数个数", List.of("--help", "extra")),
                Arguments.of("参数个数", List.of("--version", "extra")),
                Arguments.of("参数个数", List.of("--save", "Lin")),
                Arguments.of("玩家名", List.of("--save", "　", FILE)),
                Arguments.of("玩家名", List.of("--solo", " ", FILE)),
                Arguments.of("玩家名", List.of("--desktop", " ", "4242")),
                Arguments.of("数据库路径", List.of("--save", "Lin", "")),
                Arguments.of("数据库路径", List.of("--solo", "Lin", " ")),
                Arguments.of("数据库路径", List.of("--server", "0", " ")),
                Arguments.of("联机玩家名", List.of("--desktop", "小 林", "4242")),
                Arguments.of("联机玩家名", List.of("--desktop", "12345678901234567", "4242")),
                Arguments.of("0 至 65535", List.of("--server", "not-a-port", FILE)),
                Arguments.of("0 至 65535", List.of("--server", "-1", FILE)),
                Arguments.of("0 至 65535", List.of("--server", "65536", FILE)),
                Arguments.of("1 至 65535", List.of("--desktop", "Lin", "0")),
                Arguments.of("1 至 65535", List.of("--desktop", "Lin", "999999999999")));
    }

    /**
     * 参数错误应以退出码 2 结束，仅在标准错误给出简明用法提示且不写文件。
     *
     * @param expected 应在标准错误中出现的诊断片段
     * @param options 传给游戏入口的无效参数
     * @param dir 隔离子进程及其输出的临时目录
     * @throws Exception 启动子进程或检查文件失败
     */
    @ParameterizedTest
    @MethodSource("invalidOptions")
    void usageErrorsExitBeforeCreatingFiles(String expected, List<String> options, @TempDir Path dir) throws Exception {
        Result result = run(dir, options.toArray(String[]::new));
        assertEquals(2, result.status(), result.error());
        assertTrue(result.output().isBlank(), result.output());
        assertTrue(result.error().contains(expected), result.error());
        assertTrue(result.error().contains("--help"), result.error());
        assertFalse(result.error().contains("Exception"), result.error());
        assertFalse(result.error().contains("\tat "), result.error());
        assertEmptyDirectory(dir.resolve("校园 测试"));
    }

    /** 仅解析启动模式和边界参数，同时拒绝路径中的空字符及玩家名中的换行符。 */
    @Test
    void validModesCanBeParsedWithoutStartingAWindowOrServer() {
        assertNotNull(Main.parse());
        assertNotNull(Main.parse("--solo"));
        assertNotNull(Main.parse("--demo"));
        assertNotNull(Main.parse("--solo", "小 林", FILE));
        assertNotNull(Main.parse("--server", "0", FILE));
        assertNotNull(Main.parse("--server", "65535", FILE));
        assertNotNull(Main.parse("--desktop", "Lin", "1"));
        assertNotNull(Main.parse("--desktop", "Lin", "65535"));
        assertNotNull(Main.parse("--desktop", "小林_0123456789-AB", "4242"));
        assertThrows(IllegalArgumentException.class, () -> Main.parse("--save", "小林", "bad\0path"));
        assertThrows(IllegalArgumentException.class, () -> Main.parse("--desktop", "Lin\nLi", "4242"));
    }

    /**
     * 带空格的中文玩家名和路径在子进程落盘后仍能原样用于续玩。
     *
     * @param dir 存放工作目录和控制台输入输出的临时目录
     * @throws Exception 运行子进程或恢复存档失败
     */
    @Test
    void validSavePreservesSpacesAndUnicode(@TempDir Path dir) throws Exception {
        Result result = run(dir, "--save", "小 林", FILE);
        assertEquals(0, result.status(), result.error());
        assertTrue(result.output().contains("Good bye."), result.output());
        Path file = dir.resolve("校园 测试").resolve(FILE);
        assertTrue(Files.isRegularFile(file));
        assertEquals("lab", new PositionStore(file).resume("小 林", CampusMap.standard()).state().room().id());
    }

    /**
     * 合法参数指向不可写位置时，保留运行阶段的数据库异常。
     *
     * @param dir 用来模拟路径冲突的临时目录
     * @throws Exception 创建测试文件失败
     */
    @Test
    void storageFailureIsNotReportedAsAUsageError(@TempDir Path dir) throws Exception {
        Path nonDirectory = Files.createFile(dir.resolve("file"));
        Main.Launch action = Main.parse("--save", "Lin", nonDirectory.resolve("blocked.db").toString());
        assertThrows(SQLException.class, action::run);
    }

    /**
     * 确认启动过程未留下任何文件或子目录。
     *
     * @param path 子进程的工作目录
     * @throws Exception 无法列出目录内容
     */
    private static void assertEmptyDirectory(Path path) throws Exception {
        try (Stream<Path> files = Files.list(path)) {
            assertEquals(List.of(), files.toList());
        }
    }

    /**
     * 将退出状态和两个输出通道分别保存，便于检查诊断信息的去向。
     *
     * @param status 子进程退出码
     * @param output 标准输出文本
     * @param error 标准错误文本
     */
    private record Result(int status, String output, String error) {
    }

    /**
     * 将输入输出保存在工作目录外，便于检查错误启动有没有留下数据库或存档目录。
     *
     * @param dir 本次启动使用的临时根目录
     * @param options 原样传入游戏入口的参数
     * @return 子进程的退出码、标准输出和标准错误
     * @throws Exception 准备文件、启动进程、等待退出或读取结果失败
     */
    private static Result run(Path dir, String... options) throws Exception {
        Path work = Files.createDirectory(dir.resolve("校园 测试"));
        Path input = Files.write(dir.resolve("input.txt"), List.of("go south", "quit"), UTF_8);
        Path output = dir.resolve("output.txt");
        Path error = dir.resolve("error.txt");
        String binary = File.separatorChar == '\\' ? "java.exe" : "java";
        Path java = Path.of(System.getProperty("java.home"), "bin", binary);
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        List<String> command = new ArrayList<>(List.of(java.toString(), "-Djava.awt.headless=true",
                "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", classPath, Main.class.getName()));
        command.addAll(List.of(options));
        Process process = new ProcessBuilder(command).directory(work.toFile()).redirectInput(input.toFile())
                .redirectOutput(output.toFile()).redirectError(error.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "启动参数测试超时");
            return new Result(process.exitValue(), Files.readString(output, UTF_8), Files.readString(error, UTF_8));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            }
        }
    }
}
