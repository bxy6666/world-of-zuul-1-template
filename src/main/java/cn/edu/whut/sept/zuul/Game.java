package cn.edu.whut.sept.zuul;

/**
 * 创建五个校园场景，在控制台循环执行玩家输入的命令。
 *
 * <p>由 {@link Main#main(String[])} 构造游戏并调用 {@link #play()}。
 * 只有成功的移动会更新当前位置。输入不带参数的 {@code quit} 结束游戏。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game {
    /** 解析和执行共用的命令表。 */
    private final CommandRegistry commands = CommandRegistry.standard();
    /** 本局复用同一个解析器，避免多个扫描器竞争标准输入。 */
    private final Parser parser;
    /** 当前所在的房间，创建地图后指向校园正门。 */
    private Room currentRoom;

    /** 构建校园地图并连接控制台输入。 */
    public Game() {
        createRooms();
        parser = new Parser(commands);
    }

    /** 建立五个房间与八个有向出口，指定游戏起点。 */
    private void createRooms() {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");

        // 每次 setExit 只连接一个方向，因此回程需要单独配置。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);
        currentRoom = outside;
    }

    /**
     * 显示初始位置，并逐条处理输入，直到收到有效退出命令。
     *
     * @throws java.util.NoSuchElementException 未退出就读到输入流末尾时由原始解析器抛出
     */
    public void play() {
        printWelcome();
        boolean finished = false;
        while (!finished) {
            Command command = parser.getCommand();
            CommandResult result = commands.dispatch(currentRoom, command);
            currentRoom = result.room();
            if (!result.message().isEmpty()) {
                System.out.println(result.message());
            }
            finished = result.finished();
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /** 打印帮助入口、起点描述和可走方向。 */
    private void printWelcome() {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
    }
}
