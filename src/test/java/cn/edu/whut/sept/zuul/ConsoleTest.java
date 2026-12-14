package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

/** 用脚本驱动模板的标准输入输出。修改全局流期间不允许其他测试同时执行。 */
@Isolated
class ConsoleTest {
    @Test
    void parserReadsOneLineAtATimeAndRetainsOnlyTwoWords() {
        capture("  go\t south  ignored\n\nunknown north\n", () -> {
            Parser parser = new Parser();
            Command move = parser.getCommand();
            assertEquals("go", move.getCommandWord());
            assertEquals("south", move.getSecondWord());

            Command blank = parser.getCommand();
            assertTrue(blank.isUnknown());
            assertNull(blank.getSecondWord());

            Command unknown = parser.getCommand();
            assertTrue(unknown.isUnknown());
            assertEquals("north", unknown.getSecondWord());
        });
    }

    @Test
    void helpListsTheThreeOriginalCommands() {
        String output = play("help", "quit");
        List<String> lines = output.lines().toList();
        int header = lines.indexOf("Your command words are:");

        assertTrue(header >= 0, output);
        assertEquals(Set.of("go", "help", "quit"), Set.of(lines.get(header + 1).trim().split("\\s+")));
    }

    @Test
    void allFiveRoomsAreReachableAndTheOriginalPathsAreReversible() {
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

    @Test
    void invalidInputsKeepThePlayerAtTheEntrance() {
        String output = play("dance", "go", "go north", "go south", "quit");

        assertTrue(output.contains("I don't know what you mean..."), output);
        assertTrue(output.contains("Go where?"), output);
        assertTrue(output.contains("There is no door!"), output);
        assertTrue(output.contains("You are in a computing lab."), output);
    }

    @Test
    void quitWithArgumentKeepsPlayingUntilBareQuit() {
        String output = play("quit now", "go east", "quit", "go west");

        assertTrue(output.contains("Quit what?"), output);
        assertTrue(output.contains("You are in a lecture theater."), output);
        assertTrue(output.stripTrailing().endsWith("Thank you for playing.  Good bye."), output);
        assertEquals(1, output.lines().filter(line -> line.contains("main entrance")).count());
    }

    private static String play(String... commands) {
        return capture(String.join("\n", commands) + "\n", () -> Main.main(new String[0]));
    }

    private static String capture(String input, Runnable action) {
        InputStream originalInput = System.in;
        PrintStream originalOutput = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream stream = new PrintStream(bytes, true, UTF_8)) {
            // 原版 Parser 通过 Scanner(System.in) 使用当前 JVM 的默认字符集读取输入。
            System.setIn(new ByteArrayInputStream(input.getBytes(Charset.defaultCharset())));
            System.setOut(stream);
            action.run();
        } finally {
            System.setIn(originalInput);
            System.setOut(originalOutput);
        }
        return bytes.toString(UTF_8);
    }
}
