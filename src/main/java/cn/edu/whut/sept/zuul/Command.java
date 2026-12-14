package cn.edu.whut.sept.zuul;

/**
 * 一行输入经 {@link Parser} 处理后保留的命令词和可选参数。
 * 未知命令和缺少参数由两个独立的空值表示。
 */
public class Command {
    /** 已识别的首词。解析器用 null 表示空行或未知命令。 */
    private final String commandWord;
    /** 输入的第二个词，未提供时为 null。 */
    private final String secondWord;

    /**
     * 保存解析结果，不再次校验命令词。
     *
     * @param firstWord 已识别的命令词，未知时为 {@code null}
     * @param secondWord 第二个词，缺失时为 {@code null}
     */
    public Command(String firstWord, String secondWord) {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 读取首词。
     *
     * @return 命令名称，未知时为 {@code null}
     */
    public String getCommandWord() {
        return commandWord;
    }

    /**
     * 读取可选参数，例如移动方向。
     *
     * @return 第二个词，缺失时为 {@code null}
     */
    public String getSecondWord() {
        return secondWord;
    }

    /**
     * 判断解析器是否未识别命令。
     *
     * @return 首词为 {@code null} 时返回 {@code true}
     */
    public boolean isUnknown() {
        return commandWord == null;
    }

    /**
     * 判断输入中是否包含参数。
     *
     * @return 保存了第二个词时返回 {@code true}
     */
    public boolean hasSecondWord() {
        return secondWord != null;
    }
}
