package cn.edu.whut.sept.zuul;

/** 单个游戏会话。调用者按顺序提交命令，控制台和桌面端共用相同的规则。 */
public final class GameEngine {
    /** 本局可执行的行为。 */
    private final CommandRegistry commands;
    /** 只解析文本，不进行输入输出。 */
    private final Parser parser;
    /** 当前已提交的进度。 */
    private GameState state;

    /** 从校园正门和标准命令集启动一局游戏。 */
    public GameEngine() {
        this(entrance(), CommandRegistry.standard());
    }

    /**
     * 从给定位置开始，允许注入独立的命令集合。
     *
     * @param start 出生位置
     * @param commands 可用命令
     */
    public GameEngine(Room start, CommandRegistry commands) {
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
        state = new GameState(result.room(), result.finished());
        return result;
    }

    /**
     * 建立原版五个房间与八条有向出口。
     *
     * @return 校园正门
     */
    private static Room entrance() {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);
        return outside;
    }
}
