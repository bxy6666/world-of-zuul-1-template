package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;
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
    /** 当前玩家的手动存档，不随自动保存覆盖。 */
    private final ManualSlot slot;
    /** 以毫秒为单位的单调计时源。 */
    private final LongSupplier clock;
    /** 上次提交或载入进度时的时钟读数。 */
    private long tick;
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
        this(player, commands, checkpoint, new ManualSlot.Temporary(), GameEngine::now);
    }

    /**
     * 读取本进程单调时钟，避免系统日期调整影响在线计时。
     *
     * @return 毫秒读数
     */
    static long now() {
        return System.nanoTime() / 1_000_000;
    }

    /**
     * 注入两类存档与计时源，重开游戏时仅累计本次在线的时间。
     *
     * @param player 已恢复的玩家
     * @param commands 本局命令集
     * @param checkpoint 自动存档
     * @param slot 手动存档
     * @param clock 单调时钟
     */
    GameEngine(Player player, CommandRegistry commands, Checkpoint checkpoint, ManualSlot slot, LongSupplier clock) {
        this.slot = slot;
        this.clock = clock;
        tick = clock.getAsLong();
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
     * 查询存档菜单。数据库暂不可读时明确显示错误。
     *
     * @return 本人的存档视图
     */
    public SaveView saves() {
        try {
            return slot.view();
        } catch (IOException failure) {
            return SaveView.of(14, java.util.Map.of(), "暂时无法读取存档，请稍后重试。");
        }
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
        Command command = parser.parse(line);
        CommandResult result = commands.dispatch(state.player(), command);
        long now = clock.getAsLong();
        try {
            if (result.action() != null) {
                return session(result.action(), command, now);
            }
            if (result.player() != state.player()) {
                Player next = timed(result.player(), now);
                String message = result.message();
                Score ending = next.journey().ending();
                if (ending != null && state.player().journey().ending() == null) {
                    message += "\n" + ending.summary() + "\n输入 stats 回看结算，或继续探索。";
                }
                checkpoint.save(next);
                tick = now;
                result = new CommandResult(next, message, result.finished());
            }
            state = new GameState(result.player(), result.finished());
            return result;
        } catch (IOException failure) {
            return CommandResult.reply(state.player(), "Save failed. Action cancelled. 存档读写失败，进度未变。");
        }
    }

    /**
     * 只在首次通关时冻结成绩。离线时间不计入已玩时长。
     *
     * @param player 待提交状态
     * @param now 当前时钟
     * @return 附上累计时长与结算的玩家
     */
    private Player timed(Player player, long now) {
        Journey path = player.journey();
        if (path.ending() != null) {
            return player;
        }
        long millis = path.millis() + Math.max(0, now - tick);
        Score ending = player.story().done().contains(Story.Flag.RESTORED) ? Score.of(player, millis) : null;
        Journey next = new Journey(path.visited(), path.steps(), millis, ending);
        return new Player(player.name(), player.room(), player.history(), player.inventory(), next, player.story());
    }

    /**
     * 处理存档列表、存取、字号和结算命令。手动存档独立于最新自动进度，
     * 保存字号不推进任务、不改变玩家，也不重设计时起点。
     *
     * <p>{@code save list} 没有数字参数，直接读取 {@link #saves()}。
     * 只在已经验证的存取分支解析槽号，防止列表查询进入默认一号档的写入路径。</p>
     *
     * @param action 存取或查看进度
     * @param command 已校验的会话指令
     * @param now 当前时钟
     * @return 玩家可见反馈
     * @throws IOException 存取失败
     */
    private CommandResult session(SessionAction action, Command command, long now) throws IOException {
        Player current = state.player();
        switch (action) {
            case LIST -> {
                return CommandResult.reply(current, saves().summary(slot.scope()));
            }
            case FONT -> {
                int number = Integer.parseInt(command.arguments().get(0));
                slot.setFontSize(number);
                return CommandResult.reply(current, "字号已调至 " + number + "。");
            }
            case STATS -> {
                Score ending = current.journey().ending();
                String summary = ending == null ? "当前进度\n" + Score.of(current, timed(current, now).journey().millis()).summary()
                        : "首次通关结算\n" + ending.summary();
                return CommandResult.reply(current, summary);
            }
            case SAVE -> {
                int number = slotNumber(command);
                slot.write(number, timed(current, now));
                return CommandResult.reply(current, "手动存档已保存 · " + current.room().title()
                        + "（槽位 " + number + "，" + slot.scope() + "）");
            }
            case LOAD -> {
                int number = slotNumber(command);
                Optional<Player> loaded = slot.read(number);
                if (loaded.isEmpty()) {
                    return CommandResult.reply(current, "槽位 " + number + " 还没有手动存档。输入 save " + number + " 保存。");
                }
                Player next = loaded.get();
                // 先更新自动档，确保写入失败后界面与下一次启动仍显示同一份旧进度。
                checkpoint.save(next);
                state = new GameState(next, false);
                tick = now;
                return CommandResult.reply(next, "已读取手动存档 · " + next.room().title() + "（槽位 " + number + "）");
            }
            default -> throw new IllegalStateException("未知会话操作");
        }
    }

    /**
     * 读取已经过校验的存读档参数。
     *
     * @param command 数字槽位命令
     * @return 省略时为一号档
     */
    private static int slotNumber(Command command) {
        return command.arguments().isEmpty() ? 1 : Integer.parseInt(command.arguments().get(0));
    }
}
