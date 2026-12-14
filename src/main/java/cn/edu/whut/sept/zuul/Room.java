package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.Map;

/** 可通过有向出口与其他房间相连的场景。 */
public class Room {
    /** 不含位置前缀和出口列表的场景描述。 */
    private final String description;
    /** 每个方向至多对应一个相邻房间，遍历顺序不作保证。 */
    private final Map<String, Room> exits = new HashMap<>();

    /**
     * 创建一个尚未设置出口的房间。
     *
     * @param description 显示在位置前缀之后的描述
     */
    public Room(String description) {
        this.description = description;
    }

    /**
     * 设置或替换一条单向连接。需要往返时应另外为相邻房间设置反向出口。
     *
     * @param direction 方向词，查询时区分大小写
     * @param neighbor 从当前房间沿该方向前往的房间
     */
    public void setExit(String direction, Room neighbor) {
        exits.put(direction, neighbor);
    }

    /**
     * 获取简短的场景描述。
     *
     * @return 创建房间时提供的文字
     */
    public String getShortDescription() {
        return description;
    }

    /**
     * 拼接进入房间时展示的两行信息。
     *
     * @return 当前位置及换行后的出口列表
     */
    public String getLongDescription() {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 列出当前房间的出口方向。
     *
     * @return 以 {@code Exits:} 开头的文字，无出口时只显示前缀
     */
    private String getExitString() {
        StringBuilder result = new StringBuilder("Exits:");
        for (String direction : exits.keySet()) {
            result.append(' ').append(direction);
        }
        return result.toString();
    }

    /**
     * 查找指定方向的相邻房间，不改变玩家位置。
     *
     * @param direction 待查询的出口方向
     * @return 目标房间，方向没有连接时为 {@code null}
     */
    public Room getExit(String direction) {
        return exits.get(direction);
    }
}
