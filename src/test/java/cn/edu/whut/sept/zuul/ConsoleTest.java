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
    @Test
    void endOfInputWithoutQuitStopsCleanly() throws IOException {
        assertTrue(play("go east").endsWith("Good bye.\n"));
        assertTrue(play().endsWith("Good bye.\n"));
    }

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

    @Test
    void invalidInputsKeepThePlayerAtTheEntrance() throws IOException {
        String output = play("dance", "go", "go north", "go south", "quit");

        assertTrue(output.contains("I don't know what you mean..."), output);
        assertTrue(output.contains("Go where?"), output);
        assertTrue(output.contains("There is no door!"), output);
        assertTrue(output.contains("You are in a computing lab."), output);
    }

    @Test
    void quitWithArgumentKeepsPlayingUntilBareQuit() throws IOException {
        String output = play("quit now", "go east", "quit", "go west");

        assertTrue(output.contains("Quit what?"), output);
        assertTrue(output.contains("You are in a lecture theater."), output);
        assertTrue(output.stripTrailing().endsWith("Thank you for playing.  Good bye."), output);
        assertEquals(1, output.lines().filter(line -> line.contains("main entrance")).count());
    }

    private static String play(String... commands) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream stream = new PrintStream(bytes, true, UTF_8)) {
            new Game(new GameEngine(), new StringReader(String.join("\n", commands)), stream).play();
        }
        return bytes.toString(UTF_8).replace("\r\n", "\n");
    }
}
