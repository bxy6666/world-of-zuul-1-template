package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;

/** 启动控制台游戏并连接标准输入输出。 */
public final class Main {
    /** 入口类无需实例。 */
    private Main() {
    }

    /**
     * 使用 UTF-8 按行读取命令。
     *
     * @param args 留空为临时游戏，或以 --save 玩家名 数据库文件 启用存档
     * @throws IOException 读取命令失败
     */
    public static void main(String[] args) throws IOException {
        GameEngine engine;
        if (args.length == 0) {
            engine = new GameEngine();
        } else if (args.length == 3 && args[0].equals("--save")) {
            try {
                engine = new PositionStore(Path.of(args[2])).resume(args[1], CampusMap.standard());
            } catch (SQLException | IllegalArgumentException ex) {
                throw new IOException("Cannot open saved game: " + ex.getMessage(), ex);
            }
        } else {
            throw new IllegalArgumentException("Usage: java -jar zuul.jar [--save PLAYER DATABASE]");
        }
        new Game(engine, new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out).play();
    }
}
