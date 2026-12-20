package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;

/**
 * 控制台适配器，负责提示、逐行读取和显示引擎反馈。输入输出流由调用方管理。
 *
 * @author Michael Kölling and David J. Barnes
 */
public final class Game {
    /** 本次游戏的引擎。 */
    private final GameEngine engine;
    /** 控制台输入。 */
    private final BufferedReader input;
    /** 提示与反馈的输出位置。 */
    private final PrintStream output;

    /**
     * 连接独立的游戏会话与输入输出。
     *
     * @param engine 当前引擎
     * @param input 输入来源
     * @param output 文本输出
     */
    public Game(GameEngine engine, Reader input, PrintStream output) {
        this.engine = engine;
        this.input = new BufferedReader(input);
        this.output = output;
    }

    /**
     * 在主动退出或输入结束时停止循环。
     *
     * <p>控制台只负责读写。包括地图、结算和存档在内的命令均交由
     * {@link GameEngine#execute(String)} 分派，输入结束时不额外提交退出命令。</p>
     *
     * <p>控制台原样输出多行反馈，例如 {@code save list} 的每个槽位占一行。
     * 只有当整条反馈显示完成后，下一轮才会写出输入提示符。</p>
     *
     * @throws IOException 读取输入失败
     */
    public void play() throws IOException {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("World of Zuul is a new, incredibly boring adventure game.");
        output.println("Type 'help' if you need help.");
        output.println();
        output.println(engine.state().player().story().briefing());
        output.println(engine.state().room().getLongDescription());
        while (!engine.state().finished()) {
            output.print("> ");
            output.flush();
            String line = input.readLine();
            if (line == null) {
                break;
            }
            CommandResult result = engine.execute(line);
            if (!result.message().isEmpty()) {
                output.println(result.message());
            }
        }
        output.println("Thank you for playing.  Good bye.");
    }
}
