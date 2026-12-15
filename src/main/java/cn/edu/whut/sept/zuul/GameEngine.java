package cn.edu.whut.sept.zuul;

import java.io.IOException;

/** 单个游戏会话。调用者按顺序提交命令，控制台和桌面端共用相同的规则。 */
public final class GameEngine {
    /** 为位置提交提供可替换的存储方式。 */
    @FunctionalInterface
    interface Checkpoint {
        /**
         * 保存目标位置。
         *
         * @param roomId 目标标识
         * @throws IOException 无法保存
         */
        void save(String roomId) throws IOException;
    }

    /** 成功移动时使用的保存回调。 */
    private final Checkpoint checkpoint;
    /** 本局可执行的行为。 */
    private final CommandRegistry commands;
    /** 只解析文本，不进行输入输出。 */
    private final Parser parser;
    /** 当前已提交的进度。 */
    private GameState state;

    /** 从校园正门和标准命令集启动一局游戏。 */
    public GameEngine() {
        this(CampusMap.standard().start(), CommandRegistry.standard());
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
        this.checkpoint = checkpoint;
        this.commands = commands;
        parser = new Parser(commands);
        state = new GameState(start, false);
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
            return new CommandResult(state.room(), "", true);
        }
        CommandResult result = commands.dispatch(state.room(), parser.parse(line));
        if (result.room() != state.room()) {
            try {
                checkpoint.save(result.room().id());
            } catch (IOException failure) {
                return CommandResult.reply(state.room(), "Save failed. Movement cancelled.");
            }
        }
        state = new GameState(result.room(), result.finished());
        return result;
    }
}
