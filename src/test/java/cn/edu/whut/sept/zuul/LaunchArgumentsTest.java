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
    private static final String FILE = "游戏 进度/校园 #1.db";

    @Test
    void helpExitsNormallyWithoutCreatingAStore(@TempDir Path dir) throws Exception {
        Result result = run(dir, "--help");
        assertEquals(0, result.status(), result.error());
        for (String option : List.of("--help", "--solo", "--save", "--demo", "--server", "--desktop")) {
            assertTrue(result.output().contains(option), result.output());
        }
        assertFalse(result.error().contains("启动参数错误"), result.error());
        assertEmptyDirectory(dir.resolve("校园 测试"));
    }

    static Stream<Arguments> invalidOptions() {
        return Stream.of(
                Arguments.of("未知模式", List.of("--unknown")),
                Arguments.of("参数个数", List.of("--help", "extra")),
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

    @Test
    void validSavePreservesSpacesAndUnicode(@TempDir Path dir) throws Exception {
        Result result = run(dir, "--save", "小 林", FILE);
        assertEquals(0, result.status(), result.error());
        assertTrue(result.output().contains("Good bye."), result.output());
        Path file = dir.resolve("校园 测试").resolve(FILE);
        assertTrue(Files.isRegularFile(file));
        assertEquals("lab", new PositionStore(file).resume("小 林", CampusMap.standard()).state().room().id());
    }

    @Test
    void storageFailureIsNotReportedAsAUsageError(@TempDir Path dir) throws Exception {
        Path nonDirectory = Files.createFile(dir.resolve("file"));
        Main.Launch action = Main.parse("--save", "Lin", nonDirectory.resolve("blocked.db").toString());
        assertThrows(SQLException.class, action::run);
    }

    private static void assertEmptyDirectory(Path path) throws Exception {
        try (Stream<Path> files = Files.list(path)) {
            assertEquals(List.of(), files.toList());
        }
    }

    private record Result(int status, String output, String error) {
    }

    /** 输入输出保存在工作目录之外，便于检查错误启动有没有留下空数据库或存档目录。 */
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
