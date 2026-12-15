package cn.edu.whut.sept.zuul;

import java.util.NoSuchElementException;
import java.util.Scanner;

/** 从控制台逐行读取输入，按空白拆分并识别原版的两词命令。 */
public class Parser {
    /** 解析和显示帮助时使用同一份词表。 */
    private final CommandRegistry commands;
    /** 持续读取标准输入，生命周期与游戏相同。 */
    private final Scanner reader;

    /** 将解析器绑定到构造时的标准输入流。 */
    public Parser() {
        this(CommandRegistry.standard());
    }

    /**
     * 使用指定游戏的命令表。
     *
     * @param commands 本局可用的命令
     */
    public Parser(CommandRegistry commands) {
        this.commands = commands;
        reader = new Scanner(System.in);
    }

    /**
     * 显示提示符并读取一行。原版仅取前两个词，未知命令仍保留第二个词。
     *
     * @return 解析后的命令，空行或未知输入由 {@link Command#isUnknown()} 标记
     * @throws NoSuchElementException 输入流结束且已无下一行时抛出
     */
    public Command getCommand() {
        System.out.print("> ");
        String inputLine = reader.nextLine();
        // 只关闭本行的字符串扫描器，后续回合还需要读取标准输入。
        try (Scanner tokenizer = new Scanner(inputLine)) {
            String word1 = tokenizer.hasNext() ? tokenizer.next() : null;
            String word2 = tokenizer.hasNext() ? tokenizer.next() : null;
            return new Command(commands.isCommand(word1) ? word1 : null, word2);
        }
    }
}
