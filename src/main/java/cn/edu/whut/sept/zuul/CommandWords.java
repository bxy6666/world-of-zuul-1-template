package cn.edu.whut.sept.zuul;

/** 维护原版命令词，供解析器和帮助页面共用。 */
public class CommandWords {
    /** 顺序同时决定控制台帮助中各命令的出现顺序。 */
    private static final String[] VALID_COMMANDS = {"go", "quit", "help"};

    /** 使用内置的三个命令词。 */
    public CommandWords() {
    }

    /**
     * 使用区分大小写的完整单词匹配。
     *
     * @param word 待识别的首词，空行时可以为 {@code null}
     * @return 与任一内置命令相同则为 {@code true}
     */
    public boolean isCommand(String word) {
        for (String command : VALID_COMMANDS) {
            // 从非空的词表项调用 equals，使空行自然匹配失败。
            if (command.equals(word)) {
                return true;
            }
        }
        return false;
    }

    /** 按内置顺序打印命令列表，并在列表末尾换行。 */
    public void showAll() {
        for (String command : VALID_COMMANDS) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
