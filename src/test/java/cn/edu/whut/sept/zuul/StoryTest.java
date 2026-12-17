package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StoryTest {
    @Test
    void investigationChangesGoalOnceAndResetsHints() {
        GameEngine game = new GameEngine();
        assertTrue(game.execute("quest").message().contains("值班员"));
        assertTrue(game.execute("hint").message().contains("1/2"));
        CommandResult detailed = game.execute("hint");
        assertTrue(detailed.message().contains("go south"));
        assertSame(detailed.player(), game.execute("hint").player());
        game.execute("go south");
        Player player = game.execute("talk").player();
        assertTrue(game.execute("quest").message().contains("门禁卡"));
        assertEquals(0, player.story().hints());
        assertSame(player, game.execute("talk").player());
        assertTrue(game.execute("hint").message().contains("1/2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"talk student", "quest now", "hint help"})
    void unexpectedArgumentsHaveNoEffect(String command) {
        GameEngine game = new GameEngine();
        Player player = game.state().player();
        assertTrue(game.execute(command).message().startsWith("Use:"));
        assertSame(player, game.state().player());
    }

    @Test
    void optionalConversationsDoNotSkipInvestigation(@TempDir Path dir) throws Exception {
        PositionStore store = new PositionStore(dir.resolve("quest.db"));
        GameEngine game = store.resume("Lin", CampusMap.standard());
        game.execute("go west");
        assertTrue(game.execute("talk").message().contains("店长"));
        game.execute("back");
        game.execute("go east");
        assertTrue(game.execute("talk").message().contains("无人"));
        game.execute("go north");
        assertTrue(game.execute("talk").message().contains("夜班"));
        game.execute("hint");
        GameEngine reopened = store.resume("Lin", CampusMap.standard());
        assertEquals(game.state().player().story(), reopened.state().player().story());
        assertTrue(reopened.execute("quest").message().contains("夜班"));
        assertTrue(reopened.execute("quest").message().contains("值班员"));
        assertTrue(reopened.execute("hint").message().contains("2/2"));
        assertFalse(store.resume("Zhou", CampusMap.standard()).execute("quest").message().contains("夜班"));
    }

    @Test
    void taskDependenciesCannotBeSkipped() {
        for (Story.Flag flag : List.of(Story.Flag.POWERED, Story.Flag.AUTHORIZED, Story.Flag.RESTORED)) {
            assertThrows(IllegalArgumentException.class, () -> new Story(Set.of(flag), 0));
        }
    }
}
