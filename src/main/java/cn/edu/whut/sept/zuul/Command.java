package cn.edu.whut.sept.zuul;

import java.util.List;

/**
 * 已识别的首词及完整参数序列。空行或未知命令的首词为 null。
 *
 * @param word 已注册的首词或 null
 * @param arguments 参数的只读副本
 */
public record Command(String word, List<String> arguments) {
    /**
     * 保存不可变参数，调用方修改原列表不会改变命令。
     *
     * @param word 已识别的命令或 null
     * @param arguments 全部参数
     */
    public Command {
        arguments = List.copyOf(arguments);
    }

    /**
     * 判断命令是否无法识别。
     *
     * @return 未识别时为 true
     */
    public boolean isUnknown() {
        return word == null;
    }
}
