package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/** 单个游戏会话。调用者按顺序提交命令，控制台和桌面端共用相同的规则。 */
public final class GameEngine {
    /** 为进度提交提供可替换的存储方式。 */
    @FunctionalInterface
    interface Checkpoint {
        /**
         * 保存玩家进度。
         *
         * @param player 待提交的玩家快照
         * @throws IOException 无法保存
         */
        void save(Player player) throws IOException;
    }

    /** 进度更新时使用的保存回调。 */
    private final Checkpoint checkpoint;
    /** 本局可执行的行为。 */
    private final CommandRegistry commands;
    /** 只解析文本，不进行输入输出。 */
    private final Parser parser;
    /** 当前已提交的进度。 */
    private GameState state;

    /** 从校园正门和标准命令集启动一局游戏。 */
    public GameEngine() {
        this(CampusMap.standard(), new Random());
    }

    /**
     * 使用同一随机源生成初始饼干并选择后续传送落点。
     *
     * @param map 校园地图
     * @param random 可重放的随机源
     */
    GameEngine(CampusMap map, RandomGenerator random) {
        this(new Player("访客", map.start(), List.of(), Inventory.spawn(map, random)),
                CommandRegistry.standard(random), player -> { });
    }

    /**
     * 从给定位置开始，允许注入独立的命令集合。
     *
     * @param start 出生位置
     * @param commands 可用命令
     */
    public GameEngine(Room start, CommandRegistry commands) {
        this(start, commands, id -> { });
    }

    /**
     * 建立可自动保存位置的会话。
     *
     * @param start 已验证的起始房间
     * @param commands 本局命令
     * @param checkpoint 自动保存回调
     */
    GameEngine(Room start, CommandRegistry commands, Checkpoint checkpoint) {
        this(new Player(start), commands, checkpoint);
    }

    /**
     * 恢复已保存的玩家与移动历史。
     *
     * @param player 通过地图校验的玩家
     * @param commands 命令集
     * @param checkpoint 存档写入器
     */
    GameEngine(Player player, CommandRegistry commands, Checkpoint checkpoint) {
        this.checkpoint = checkpoint;
        this.commands = commands;
        parser = new Parser(commands);
        state = new GameState(player, false);
    }

    /**
     * 读取最近一次执行后的状态。
     *
     * @return 当前状态
     */
    public GameState state() {
        return state;
    }

    /**
     * 执行一条命令。结束后的调用不会重开游戏或移动玩家。
     *
     * @param line 一行输入
     * @return 操作结果，包含处理后的房间和反馈
     */
    public CommandResult execute(String line) {
        if (state.finished()) {
            return new CommandResult(state.player(), "", true);
        }
        CommandResult result = commands.dispatch(state.player(), parser.parse(line));
        if (result.player() != state.player()) {
            try {
                checkpoint.save(result.player());
            } catch (IOException failure) {
                return CommandResult.reply(state.player(), "Save failed. Action cancelled.");
            }
        }
        state = new GameState(result.player(), result.finished());
        return result;
    }
}
