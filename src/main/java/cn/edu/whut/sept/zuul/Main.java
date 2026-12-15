package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** 启动控制台游戏并连接标准输入输出。 */
public final class Main {
    /** 入口类无需实例。 */
    private Main() {
    }

    /**
     * 使用 UTF-8 按行读取命令。
     *
     * @param args 预留启动参数
     * @throws IOException 读取命令失败
     */
    public static void main(String[] args) throws IOException {
        new Game(new GameEngine(), new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out).play();
    }
}
