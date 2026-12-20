package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

/** 通过真实引擎快照驱动场景按钮，不需创建顶层窗口，可在无显示器环境复跑。 */
class SceneActionsTest {
    /** 每个测试独立使用一局游戏，按钮回调直接交给该局引擎。 */
    private final GameEngine game = new GameEngine();

    /**
     * 按当前玩家的位置和存档生成按钮所需的界面数据。
     *
     * @return 包含当前玩家和结束状态的快照
     */
    private GameSnapshot snapshot() {
        Player player = game.state().player();
        return GameSnapshot.from(player, Map.of(player.name(), player.room().id()), "",
                game.state().finished(), game.saves());
    }

    /**
     * 用最新快照刷新操作区，核对首个按钮的文字和状态后立即触发。
     *
     * @param actions 待刷新的场景操作区
     * @param expected 预期按钮文字
     */
    private void click(SceneActions actions, String expected) {
        actions.refresh(snapshot());
        JButton button = (JButton) actions.getComponent(0);
        assertEquals(expected, button.getText());
        assertTrue(button.isEnabled());
        button.doClick(0);
    }

    /**
     * 不离开阶梯教室，按钮也应随笔记的拾取、阅读与丢弃而变化。
     *
     * @throws Exception 事件线程执行操作失败或等待中断
     */
    @Test
    void sameRoomReactsToPickupReadingAndDropping() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SceneActions actions = new SceneActions(game::execute);
            game.execute("go east");
            click(actions, "拾取笔记");
            assertFalse(game.state().player().story().done().contains(Story.Flag.NOTE));
            click(actions, "阅读笔记");
            assertTrue(game.state().player().story().done().contains(Story.Flag.NOTE));
            game.execute("drop notebook");
            click(actions, "拾取笔记");
            assertEquals(1, game.state().player().inventory().bag().size());
        });
    }

    /**
     * 找回门禁卡先将其移到当前房间，另行拾取后才会进入背包。
     *
     * @throws Exception 事件线程执行操作失败或等待中断
     */
    @Test
    void misplacedCardReturnsToGroundBeforeItCanBeTaken() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SceneActions actions = new SceneActions(game::execute);
            PuzzleTest.play(game, "go south;go east;take keycard;go west;drop keycard;go east");
            click(actions, "找回门禁卡");
            assertTrue(game.state().player().inventory().bag().isEmpty());
            click(actions, "拾取门禁卡");
            assertEquals("keycard", game.state().player().inventory().bag().get(0).name());
            click(actions, "查看下一步");
        });
    }

    /**
     * 没有卡时刷卡失败，成功开仓后才显示进入仓库和拾取保险丝的操作。
     *
     * @throws Exception 事件线程执行操作失败或等待中断
     */
    @Test
    void lockedDoorOnlySwitchesToTravelAfterSuccessfulUnlock() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SceneActions actions = new SceneActions(game::execute);
            game.execute("go west");
            click(actions, "刷卡开仓");
            assertTrue(game.state().player().story().done().isEmpty());
            game.execute("go east");
            PuzzleTest.play(game, PuzzleTest.CARD);
            click(actions, "刷卡开仓");
            assertTrue(game.state().player().story().done().contains(Story.Flag.OPENED));
            click(actions, "进入地下仓库");
            assertEquals("warehouse", game.state().room().id());
            click(actions, "拾取保险丝");
            assertTrue(game.state().player().inventory().bag().stream().anyMatch(item -> item.name().equals("fuse")));
        });
    }

    /**
     * 沿维修和授权路线通关，载入通关前的存档后应重新显示恢复系统按钮。
     *
     * @throws Exception 事件线程执行操作失败或等待中断
     */
    @Test
    void repairAndEndingFollowTheEngineThroughManualRollback() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SceneActions actions = new SceneActions(game::execute);
            PuzzleTest.play(game, PuzzleTest.KIT);
            click(actions, "维修配电柜");
            click(actions, "查看下一步");
            PuzzleTest.play(game, PuzzleTest.DATA);
            actions.refresh(snapshot());
            assertEquals("输入密码", ((JButton) actions.getComponent(0)).getText());
            game.execute("unlock 3142");
            click(actions, "进入中央控制室");
            game.execute("save");
            click(actions, "恢复系统");
            actions.refresh(snapshot());
            assertNotNull(snapshot().ending());
            assertEquals("通关结算", ((JButton) actions.getComponent(0)).getText());
            game.execute("load");
            assertNull(snapshot().ending());
            click(actions, "恢复系统");
        });
    }

    /** 桌面反馈使用中文地名并保留回退步数，原始移动消息仍可供控制台显示。 */
    @Test
    void desktopUsesChineseLocationAndPreservesMultiStepFeedback() {
        CommandResult first = game.execute("go south");
        assertEquals("到达 计算机实验室 · 已保存", GameSnapshot.arrival(first));
        assertTrue(first.message().contains("computing lab"));
        game.execute("go east");
        assertEquals("已返回 2 步 · 校园正门 · 已保存", GameSnapshot.arrival(game.execute("back 2")));
    }

    /**
     * 相同快照应复用按钮，禁用期间或退出后刷新不能重新触发命令。
     *
     * @throws Exception 事件线程执行操作失败或等待中断
     */
    @Test
    void staleRefreshDoesNotStealFocusOrReenableClosedControls() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var sent = new ArrayList<String>();
            SceneActions actions = new SceneActions(sent::add);
            click(actions, "查看当前目标");
            JButton original = (JButton) actions.getComponent(0);
            actions.refresh(snapshot());
            assertSame(original, actions.getComponent(0));
            actions.setEnabled(false);
            original.doClick(0);
            assertFalse(original.isEnabled());
            game.execute("go south");
            actions.refresh(snapshot());
            JButton replacement = (JButton) actions.getComponent(0);
            assertFalse(replacement.isEnabled());
            actions.setEnabled(true);
            game.execute("quit");
            actions.refresh(snapshot());
            replacement.doClick(0);
            assertEquals(java.util.List.of("quest"), sent);
        });
    }
}
