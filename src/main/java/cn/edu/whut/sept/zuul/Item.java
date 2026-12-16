package cn.edu.whut.sept.zuul;

/**
 * 一个可携带的校园物件。名称也用作命令中的选择词。
 *
 * @param name 名称，可包含多个单词
 * @param description 物品说明
 * @param grams 以克为单位的正整数重量
 */
public record Item(String name, String description, int grams) {
    /**
     * 拒绝空白、命令保留字和无效重量。
     *
     * @param name 物品名
     * @param description 说明
     * @param grams 克数
     */
    public Item {
        if (name == null || name.isBlank() || name.strip().equalsIgnoreCase("all")
                || description == null || description.isBlank() || grams <= 0) {
            throw new IllegalArgumentException("Invalid item name, description or weight");
        }
        name = name.strip().replaceAll("\\p{javaWhitespace}+", " ");
        description = description.strip();
    }

    /**
     * 组合名称、重量和用途，供控制台和桌面端共用。
     *
     * @return 单件物品详情
     */
    public String details() {
        return name + " (" + grams + " g) · " + description;
    }
}
