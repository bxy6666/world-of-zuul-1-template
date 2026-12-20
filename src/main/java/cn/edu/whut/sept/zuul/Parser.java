package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** 纯文本解析器，不持有输入流，保留大小写和全部参数。 */
public final class Parser {
    /**
     * 按 {@link Character#isWhitespace(int)} 识别空白。
     * 与 {@link String#strip()} 共用判定规则，避免同一个字符在行首和词间表现不同。
     */
    private static final Pattern SPACE = Pattern.compile("\\p{javaWhitespace}+");
    /** 当前引擎使用的注册表。 */
    private final CommandRegistry commands;

    /**
     * 复用引擎的命令表。
     *
     * @param commands 本局可用命令
     */
    public Parser(CommandRegistry commands) {
        this.commands = commands;
    }

    /**
     * 拆分一行输入。多余的参数由每个命令自行校验。
     *
     * <p>保留参数的原始大小写。无论从控制台还是桌面输入，命令词都先经过
     * {@link CommandRegistry#isCommand(String)}，未注册的词不会发给业务处理器。
     * 例如输入 {@code help quit} 时，只解析出一个帮助命令，
     * {@code quit} 作为普通参数保留，不会产生第二次分派。</p>
     *
     * @param line 输入行，null 视作空行
     * @return 首词及全部参数
     */
    public Command parse(String line) {
        if (line == null || line.isBlank()) {
            return new Command(null, List.of());
        }
        String[] words = words(line);
        String name = commands.isCommand(words[0]) ? words[0] : null;
        return new Command(name, Arrays.asList(words).subList(1, words.length));
    }

    /**
     * 让桌面确认和引擎执行按相同的空白字符划分单词，包括中文输入法的全角空格。
     * 此处保留大小写，命令词和物品名称分别按各自的规则匹配。
     *
     * @param line 非空引用的原始输入
     * @return 去掉首尾空白后得到的词序列，空白行产生一个空字符串
     */
    static String[] words(String line) {
        return SPACE.split(line.strip());
    }
}
