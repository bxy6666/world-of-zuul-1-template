package cn.edu.whut.sept.zuul;

/** 控制台入口。每次启动都在校园正门创建一场新游戏。 */
public class Main {
    /** 使用默认的控制台输入和输出。 */
    public Main() {
    }

    /**
     * 在当前线程运行命令循环，直到玩家请求退出。
     *
     * @param args 启动参数，原版未使用
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}
