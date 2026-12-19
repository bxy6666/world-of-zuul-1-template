package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.Map;
import java.util.random.RandomGenerator;

/** 可通过有向出口与其他房间相连的场景。 */
public class Room {
    /** 用于配置、存档和网络同步的稳定标识。 */
    private final String id;
    /** 界面显示的名称。 */
    private final String title;
    /** 建图完成后，各房间共享同一份只读场景目录。 */
    private List<Room> campus;
    /** 非空时本房间是中转站，仅能落到已经校验的普通房间。 */
    private List<Room> destinations = List.of();

    /**
     * 设置传送落点，地图加载完成后禁止修改。
     *
     * @param targets 校验过的候选房间
     */
    void setDestinations(List<Room> targets) {
        if (campus != null) {
            throw new IllegalStateException("地图已锁定");
        }
        destinations = List.copyOf(targets);
    }

    /**
     * 判断是否为传送房间。
     *
     * @return 是否立即传送
     */
    public boolean isPortal() {
        return !destinations.isEmpty();
    }

    /**
     * 进门只抽取一次，不递归触发其他传送。
     *
     * @param random 当前会话随机源
     * @return 最终落点
     */
    Room arrive(RandomGenerator random) {
        return isPortal() ? destinations.get(random.nextInt(destinations.size())) : this;
    }

    /** 地图允许在这些公共区域生成魔法饼干。 */
    private boolean cookieSpawn;

    /** 将当前场景标为初始可生成物品的公共区域。 */
    void allowCookie() {
        if (campus != null) {
            throw new IllegalStateException("地图已锁定");
        }
        cookieSpawn = true;
    }

    /**
     * 是否可在新游戏中随机放置饼干。
     *
     * @return 地图中配置的标记
     */
    boolean cookieSpawn() {
        return cookieSpawn;
    }

    /** 场景配置的初始物品，装载完成后只读。 */
    private final List<Item> contents = new ArrayList<>();

    /**
     * 添加一件物品，同类物品可以有多份。
     *
     * @param item 待放入的物品
     */
    void place(Item item) {
        if (campus != null) {
            throw new IllegalStateException("初始物品已经锁定");
        }
        contents.add(java.util.Objects.requireNonNull(item));
    }

    /**
     * 查询初始物品，保留配置顺序。
     *
     * @return 只读的房间物品
     */
    public List<Item> items() {
        return List.copyOf(contents);
    }

    /** 不含位置前缀和出口列表的场景描述。 */
    private final String description;
    /** 每个方向至多对应一个相邻房间，按配置顺序遍历。 */
    private final Map<String, Room> exits = new LinkedHashMap<>();

    /**
     * 创建一个尚未设置出口的房间。
     *
     * @param description 显示在位置前缀之后的描述
     */
    public Room(String description) {
        this(description, description, description);
    }

    /**
     * 从地图中的定义建立场景。
     *
     * @param id 跨会话的房间标识
     * @param title 中文名称
     * @param description 控制台描述
     */
    Room(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    /**
     * 读取唯一标识。
     *
     * @return 房间标识
     */
    public String id() {
        return id;
    }

    /**
     * 读取场景名。
     *
     * @return 场景标题
     */
    public String title() {
        return title;
    }

    /**
     * 列出所有有效出口。
     *
     * @return 只读方向集合
     */
    public Set<String> directions() {
        return Collections.unmodifiableSet(exits.keySet());
    }

    /**
     * 列出离开此场景可能抵达的所有房间。
     *
     * <p>传送室没有普通出口。校验地图必须枚举全部候选，不能调用
     * {@link #arrive(RandomGenerator)} 抽样，否则同一份地图会随随机种子改变校验结果。</p>
     *
     * @return 普通出口或传送候选，调用者不能改变连接
     */
    Collection<Room> neighbors() {
        return isPortal() ? destinations : Collections.unmodifiableCollection(exits.values());
    }

    /**
     * 固定地图结构和共享目录。
     *
     * @param rooms 已完成可达性验证的全部场景
     */
    void seal(List<Room> rooms) {
        if (campus != null) {
            throw new IllegalStateException("地图已锁定");
        }
        campus = List.copyOf(rooms);
    }

    /**
     * 读取探索统计的场景范围。
     *
     * <p>单向路尽头也沿用建图时的目录，避免走过的场景从分母消失。
     * 手工创建的样例房间可继续配置出口，查询时按现有连接遍历。</p>
     *
     * @return 当前地图的全部场景
     */
    List<Room> campus() {
        return campus != null ? campus : CampusMap.reachableFrom(this);
    }

    /**
     * 设置或替换一条单向连接。需要往返时应另外为相邻房间设置反向出口。
     *
     * @param direction 方向词，查询时区分大小写
     * @param neighbor 从当前房间沿该方向前往的房间
     */
    public void setExit(String direction, Room neighbor) {
        if (campus != null) {
            throw new IllegalStateException("地图已完成校验，无法修改出口");
        }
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
