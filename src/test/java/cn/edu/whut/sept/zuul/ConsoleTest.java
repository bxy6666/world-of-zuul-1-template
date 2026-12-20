package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 用可替换的流驱动控制台，避免修改 JVM 的全局输入输出。 */
class ConsoleTest {
    /**
     * 空输入和省略末尾换行的命令都能在流结束时正常退出。
     *
     * @throws IOException 控制台读取输入失败
     */
    @Test
    void endOfInputWithoutQuitStopsCleanly() throws IOException {
        assertTrue(play("go east").endsWith("Good bye.\n"));
        assertTrue(play().endsWith("Good bye.\n"));
    }

    /**
     * 帮助列表应同时包含模板命令和新增命令，不依赖显示顺序。
     *
     * @throws IOException 控制台读取输入失败
     */
    @Test
    void helpIncludesOriginalAndRegisteredCommands() throws IOException {
        String output = play("help", "quit");
        List<String> lines = output.lines().toList();
        int header = lines.indexOf("Your command words are:");

        assertTrue(header >= 0, output);
        assertEquals(Set.of("go", "help", "quit", "look", "back", "take", "drop", "items", "eat", "map", "quest", "talk", "hint",
                        "unlock", "use", "repair", "recover", "save", "load", "stats", "font"),
                Set.of(lines.get(header + 1).trim().split("\\s+")));
    }

    /**
     * 逐站核对模板五个场景的往返路线和房间描述。
     *
     * @throws IOException 控制台读取输入失败
     */
    @Test
    void allFiveRoomsAreReachableAndTheOriginalPathsAreReversible() throws IOException {
        String output = play("go west", "go east", "go east", "go west",
                "go south", "go east", "go west", "go north", "quit");
        String entrance = "You are outside the main entrance of the university.";
        String lab = "You are in a computing lab.";

        assertEquals(List.of(entrance, "You are in the campus pub.", entrance,
                        "You are in a lecture theater.", entrance, lab,
                        "You are in the computing admin office.", lab, entrance),
                output.lines().map(line -> line.replaceFirst("^> ", ""))
                        .filter(line -> line.startsWith("You are ")).toList());
    }

    /**
     * 未知命令、缺方向和无出口各有提示，随后仍可从正门向南进入实验室。
     *
     * @throws IOException 控制台读取输入失败
     */
    @Test
    void invalidInputsKeepThePlayerAtTheEntrance() throws IOException {
        String output = play("dance", "go", "go north", "go south", "quit");

        assertTrue(output.contains("I don't know what you mean..."), output);
        assertTrue(output.contains("Go where?"), output);
        assertTrue(output.contains("There is no door!"), output);
        assertTrue(output.contains("You are in a computing lab."), output);
    }

    /**
     * 带参数的退出命令被拒绝，只有无参数退出才会停止读取后续命令。
     *
     * @throws IOException 控制台读取输入失败
     */
    @Test
    void quitWithArgumentKeepsPlayingUntilBareQuit() throws IOException {
        String output = play("quit now", "go east", "quit", "go west");

        assertTrue(output.contains("Quit what?"), output);
        assertTrue(output.contains("You are in a lecture theater."), output);
        assertTrue(output.stripTrailing().endsWith("Thank you for playing.  Good bye."), output);
        assertEquals(1, output.lines().filter(line -> line.contains("main entrance")).count());
    }

    /**
     * 在新会话中逐行执行命令，保留最后一行没有换行符的输入情形。
     *
     * @param commands 按执行顺序排列的命令
     * @return 将换行统一为 LF 的控制台文本
     * @throws IOException 控制台读取输入失败
     */
    private static String play(String... commands) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream stream = new PrintStream(bytes, true, UTF_8)) {
            new Game(new GameEngine(), new StringReader(String.join("\n", commands)), stream).play();
        }
        return bytes.toString(UTF_8).replace("\r\n", "\n");
    }
}
