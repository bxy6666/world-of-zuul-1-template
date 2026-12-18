package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.random.RandomGenerator;

/** 识别、分派和帮助共用的有序命令表。 */
public final class CommandRegistry {
    /** 按注册顺序显示帮助。 */
    private final Map<String, GameCommand> commands = new LinkedHashMap<>();

    /** 创建空注册表，供不同游戏模式选择命令。 */
    public CommandRegistry() {
    }

    /**
     * 建立校园游戏命令集。
     *
     * @return 新注册表，修改不会影响其他会话
     */
    public static CommandRegistry standard() {
        return standard(new Random());
    }

    /**
     * 为一局游戏指定随机源，便于重放传送结果。
     *
     * @param random 传送随机源
     * @return 独立命令集
     */
    static CommandRegistry standard(RandomGenerator random) {
        CommandRegistry registry = new CommandRegistry();
        registry.register("go", new GoCommand(random));
        registry.register("quit", new QuitCommand());
        registry.register("help", new HelpCommand(registry));
        registry.register("look", new LookCommand());
        registry.register("back", new BackCommand());
        InventoryCommands.register(registry);
        registry.register("map", Journey::map);
        Story.register(registry);
        PuzzleCommands.register(registry);
        registry.register("save", SessionAction.SAVE);
        registry.register("load", SessionAction.LOAD);
        registry.register("stats", SessionAction.STATS);
        registry.register("font", SessionAction.FONT);
        return registry;
    }

    /**
     * 添加一项新行为，拒绝覆盖已存在的实现。
     *
     * @param word 区分大小写且不含空白的命令词
     * @param handler 实现
     * @throws IllegalArgumentException 名称无效或已注册
     */
    public void register(String word, GameCommand handler) {
        if (word == null || word.isEmpty() || word.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Invalid command word");
        }
        if (commands.putIfAbsent(word, Objects.requireNonNull(handler)) != null) {
            throw new IllegalArgumentException("Duplicate command: " + word);
        }
    }

    /**
     * 判断命令是否已注册。
     *
     * @param word 输入的首词
     * @return 是否有对应的实现
     */
    public boolean isCommand(String word) {
        return commands.containsKey(word);
    }

    /**
     * 列出当前注册的全部命令。
     *
     * @return 按注册顺序排列的命令名
     */
    public String names() {
        return String.join("  ", commands.keySet());
    }

    /**
     * 查找并执行命令，未知输入保留原位置。
     *
     * @param player 当前玩家
     * @param command 本轮输入
     * @return 本轮处理结果
     */
    public CommandResult dispatch(Player player, Command command) {
        GameCommand handler = commands.get(command.word());
        return handler == null
                ? CommandResult.reply(player, "I don't know what you mean...")
                : handler.execute(player, command);
    }
}
