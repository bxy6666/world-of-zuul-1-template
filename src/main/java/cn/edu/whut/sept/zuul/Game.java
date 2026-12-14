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
    /** 本局复用同一个解析器，避免多个扫描器竞争标准输入。 */
    private final Parser parser;
    /** 当前所在的房间，创建地图后指向校园正门。 */
    private Room currentRoom;

    /** 构建校园地图并连接控制台输入。 */
    public Game() {
        createRooms();
        parser = new Parser();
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
            finished = processCommand(command);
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

    /**
     * 根据命令词分派本回合操作。
     *
     * @param command 本轮解析结果，包括无法识别的输入
     * @return 仅当玩家输入无参数的 {@code quit} 时返回 {@code true}
     */
    private boolean processCommand(Command command) {
        // 未知命令没有首词，必须先处理才能安全地比较字符串。
        if (command.isUnknown()) {
            System.out.println("I don't know what you mean...");
            return false;
        }
        String commandWord = command.getCommandWord();
        if (commandWord.equals("help")) {
            printHelp();
        } else if (commandWord.equals("go")) {
            goRoom(command);
        } else if (commandWord.equals("quit")) {
            return quit(command);
        }
        return false;
    }

    /** 打印场景提示，委托解析器列出可识别的命令。 */
    private void printHelp() {
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        System.out.println();
        System.out.println("Your command words are:");
        parser.showCommands();
    }

    /**
     * 沿指定方向移动，缺少方向或出口时保留当前位置。
     *
     * @param command 第二个词应为出口方向的移动命令
     */
    private void goRoom(Command command) {
        if (!command.hasSecondWord()) {
            System.out.println("Go where?");
            return;
        }
        Room nextRoom = currentRoom.getExit(command.getSecondWord());
        if (nextRoom == null) {
            System.out.println("There is no door!");
        } else {
            // 先确认目标存在，避免失败的移动清空当前位置。
            currentRoom = nextRoom;
            System.out.println(currentRoom.getLongDescription());
        }
    }

    /**
     * 拒绝带参数的退出命令，交回主循环继续读取下一行。
     *
     * @param command 玩家输入的退出命令
     * @return 没有提供第二个词时返回 {@code true}
     */
    private boolean quit(Command command) {
        if (command.hasSecondWord()) {
            System.out.println("Quit what?");
            return false;
        }
        return true;
    }
}
