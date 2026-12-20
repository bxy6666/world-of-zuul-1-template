package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 通过真正的控制台入口重启游戏，避免同一进程的缓存掩盖落盘问题。 */
class ConsoleRestartTest {
    /**
     * 在含中文和空格的路径上验证重启后自动档、一号档与覆盖后的二号档互相独立。
     *
     * @param dir 存放数据库和进程输入输出的临时目录
     * @throws Exception 控制台启动、文件读写或存档恢复失败
     */
    @Test
    void overwritingOneSlotKeepsAutoAndSiblingDistinctAcrossProcesses(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("校园 进度.db");
        String first = run(file, "save", "save 2", "take lamp", "go south", "talk", "save 2",
                "go east", "drop lamp", "font 18", "quit");
        assertTrue(first.contains("手动存档已保存 · 计算机实验室（槽位 2"), first);

        // 第二个进程先读到办公室的最新进度，再用覆盖后的二号档恢复实验室和背包。
        String second = run(file, "items", "load 2", "items", "quit");
        assertTrue(second.contains("You are in the computing admin office."), second);
        assertTrue(second.contains("背包 0 / 10000 g"), second);
        assertTrue(second.contains("已读取手动存档 · 计算机实验室（槽位 2）"), second);
        assertTrue(second.contains("背包 600 / 10000 g"), second);

        GameEngine restored = new PositionStore(file).resume("Lin", CampusMap.standard());
        Player player = restored.state().player();
        assertEquals("lab", player.room().id());
        assertEquals(List.of("outside"), player.history().stream().map(Room::id).toList());
        assertEquals(List.of("lamp"), player.inventory().bag().stream().map(Item::name).toList());
        assertTrue(player.story().objective().contains("门禁卡"));
        assertEquals(18, restored.saves().fontSize());
        assertEquals("outside", restored.execute("load 1").room().id());
        assertTrue(restored.state().player().inventory().bag().isEmpty());
    }

    /**
     * 损坏二号档后尝试覆盖，再写入三号档并检查原始内容及时间戳。
     *
     * @param dir 存放损坏档案和进程输入输出的临时目录
     * @throws Exception 控制台运行或数据库读写失败
     */
    @Test
    void unreadableSlotSurvivesConsoleSaveAndOtherSlotsStillWork(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("damaged.db");
        run(file, "go south", "save 2", "back", "quit");
        String url = "jdbc:sqlite:" + file.toUri().toASCIIString();
        try (var db = DriverManager.getConnection(url); var sql = db.createStatement()) {
            assertEquals(1, sql.executeUpdate("UPDATE manual_saves SET progress = '{', saved_at = 17 WHERE slot = 2"));
        }

        String output = run(file, "save 2", "go east", "save 3", "back", "load 3", "quit");
        assertTrue(output.contains("存档读写失败，进度未变"), output);
        assertTrue(output.contains("已读取手动存档 · 阶梯教室（槽位 3）"), output);
        try (var db = DriverManager.getConnection(url); var sql = db.createStatement();
                var row = sql.executeQuery("SELECT room_id, progress, saved_at FROM manual_saves WHERE slot = 2")) {
            assertTrue(row.next());
            assertEquals("lab", row.getString(1), "无法读取时应保留原始位置与载荷");
            assertEquals("{", row.getString(2));
            assertEquals(17L, row.getLong(3));
        }
        GameEngine restored = new PositionStore(file).resume("Lin", CampusMap.standard());
        assertEquals("theater", restored.state().room().id());
        assertFalse(restored.saves().usable(2));
        assertTrue(restored.saves().usable(3));
    }

    /**
     * 在 Maven 的 test 阶段直接使用编译后的类及依赖，打包之前即可运行。
     * 重定向到临时文件，避免输出缓冲区填满阻塞进程，超时或中断时回收虚拟机。
     *
     * @param file 当前用例专属的数据库文件
     * @param commands 逐行输入的控制台命令
     * @return 控制台输出和错误信息
     * @throws Exception 文件读写、进程启动或等待失败
     */
    private static String run(Path file, String... commands) throws Exception {
        Path dir = file.getParent();
        Path input = Files.createTempFile(dir, "commands-", ".txt");
        Path output = Files.createTempFile(dir, "console-", ".log");
        Files.write(input, List.of(commands), UTF_8);
        String binary = java.io.File.separatorChar == '\\' ? "java.exe" : "java";
        Path java = Path.of(System.getProperty("java.home"), "bin", binary);
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(java.toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8",
                "-cp", classPath, Main.class.getName(), "--save", "Lin", file.toString())
                .redirectInput(input.toFile()).redirectOutput(output.toFile()).redirectErrorStream(true).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "控制台进程未按时退出");
            String text = Files.readString(output, UTF_8);
            assertEquals(0, process.exitValue(), text);
            assertTrue(text.contains("Good bye."), text);
            return text;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            }
        }
    }
}
