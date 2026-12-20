package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.random.RandomGenerator;

/** 识别、分派和帮助共用的有序命令表。 */
public final class CommandRegistry {
    /** 按注册顺序显示帮助。 */
    private final Map<String, Entry> commands = new LinkedHashMap<>();

    /**
     * 一个命令词同时绑定行为和可供玩家查阅的用法。
     *
     * @param handler 实际执行命令时调用的处理器
     * @param usage 不执行处理器即可读取的说明
     */
    private record Entry(GameCommand handler, String usage) {
    }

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
        registry.register("go", new GoCommand(random), "go <方向> · 例如 go south，沿出口移动");
        registry.register("quit", new QuitCommand(), "quit · 退出游戏");
        registry.register("help", new HelpCommand(registry), "help [命令名] · 例如 help back");
        registry.register("look", new LookCommand(), "look [物品名] · 查看场景或指定物品");
        registry.register("back", new BackCommand(), "back [步数] 或 back list · 沿来路返回或预览路线");
        InventoryCommands.register(registry);
        registry.register("map", Journey::map, "map · 查看校园地图和探索进度");
        Story.register(registry);
        PuzzleCommands.register(registry);
        registry.register("save", SessionAction.SAVE, "save [1-3] · 默认保存到一号档，save list 查看存档");
        registry.register("load", SessionAction.LOAD, "load [1-3] · 读取手动存档并更新自动进度");
        registry.register("stats", SessionAction.STATS, "stats · 查看探索和首次通关成绩");
        registry.register("font", SessionAction.FONT, "font 14|16|18 · 设置记录与输入字号");
        return registry;
    }

    /**
     * 为不需要额外参数说明的命令注册行为，帮助主题默认显示命令名。
     * 需要示例时使用 {@link #register(String, GameCommand, String)}。
     *
     * @param word 区分大小写且不含空白的命令词
     * @param handler 实现
     * @throws IllegalArgumentException 名称无效或已注册
     */
    public void register(String word, GameCommand handler) {
        register(word, handler, word);
    }

    /**
     * 绑定处理器与用法说明。
     *
     * @param word 唯一的命令词
     * @param handler 对应的处理器
     * @param usage 查询时显示的非空用法
     * @throws IllegalArgumentException 名称无效、重复注册或说明为空
     */
    public void register(String word, GameCommand handler, String usage) {
        if (word == null || word.isEmpty() || word.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Invalid command word");
        }
        if (usage == null || usage.isBlank()) {
            throw new IllegalArgumentException("Empty command usage");
        }
        // 同一个条目同时发布处理器和帮助，重复注册不会只替换其中一项。
        if (commands.putIfAbsent(word, new Entry(Objects.requireNonNull(handler), usage)) != null) {
            throw new IllegalArgumentException("Duplicate command: " + word);
        }
    }

    /**
     * 在解析时使用的同一张注册表中查询说明，按原样区分命令词的大小写。
     * 查询不调用处理器，因此不会触发移动、退出或写入存档。
     *
     * @param word 命令名
     * @return 用法或未知命令提示
     */
    String usage(String word) {
        Entry entry = commands.get(word);
        return entry == null ? "未知命令，输入 help 查看命令列表。" : entry.usage();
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
        Entry entry = commands.get(command.word());
        return entry == null
                ? CommandResult.reply(player, "I don't know what you mean...")
                : entry.handler().execute(player, command);
    }
}
