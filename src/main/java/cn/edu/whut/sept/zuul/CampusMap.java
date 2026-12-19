package cn.edu.whut.sept.zuul;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 以房间标识为索引的校园地图。每次加载都建立独立的房间图。
 *
 * <p>地图包含起点 {@code start} 和房间数组 {@code rooms}。每个房间的
 * {@code exits} 将方向映射到目标房间标识，回程需要单独声明。</p>
 */
public final class CampusMap {
    /** 严格解析 JSON，防止未加引号的属性名等配置错误被忽略。 */
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    /** 与移动命令使用的方向词一致。 */
    private static final Set<String> DIRECTIONS = Set.of("north", "east", "south", "west");
    /** 按配置顺序索引所有房间。 */
    private final Map<String, Room> byId;
    /** 玩家新建游戏时所在的房间。 */
    private final Room start;

    /**
     * 保存已解析的房间索引，检查起点及所有有向路径。
     *
     * @param rooms 已完成出口连接的房间
     * @param startId 起点标识
     */
    private CampusMap(Map<String, Room> rooms, String startId) {
        byId = Collections.unmodifiableMap(rooms);
        start = byId.get(startId);
        if (start == null) {
            throw new IllegalArgumentException("地图起点不存在 " + startId);
        }
        List<Room> campus = reachableFrom(start);
        if (campus.size() != rooms.size()) {
            Set<Room> missing = new LinkedHashSet<>(rooms.values());
            missing.removeAll(campus);
            throw new IllegalArgumentException("从起点无法到达房间 " + missing.iterator().next().id());
        }
        // 等所有房间通过验证再锁定，避免把部分地图作为完整目录交给玩家。
        campus.forEach(room -> room.seal(campus));
    }

    /**
     * 从应用资源根目录加载 UTF-8 编码的 {@code campus.json}。
     *
     * @return 新建的校园地图
     * @throws IllegalStateException 找不到或无法关闭地图资源
     * @throws IllegalArgumentException 地图语法或内容不合法
     */
    public static CampusMap standard() {
        InputStream input = CampusMap.class.getResourceAsStream("/campus.json");
        if (input == null) {
            throw new IllegalStateException("缺少地图资源 /campus.json");
        }
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException ex) {
            throw new IllegalStateException("关闭地图资源失败", ex);
        }
    }

    /**
     * 先建立房间索引，再解析出口，使目标可以出现在配置的任意位置。
     *
     * @param source JSON 字符流，由调用方负责关闭
     * @return 所有房间均可从起点到达的地图
     * @throws IllegalArgumentException 读取失败，或字段、标识、出口及可达性校验失败
     */
    public static CampusMap parse(Reader source) {
        if (source == null) {
            throw new IllegalArgumentException("缺少地图输入流");
        }
        JsonElement root;
        try {
            root = JSON.fromJson(source, JsonElement.class);
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("地图 JSON 读取失败", ex);
        }
        JsonObject map = object(root, "地图");
        String startId = text(map.get("start"), "start");
        JsonElement definitions = map.get("rooms");
        if (definitions == null || !definitions.isJsonArray() || definitions.getAsJsonArray().isEmpty()) {
            throw new IllegalArgumentException("rooms 必须为非空数组");
        }

        Map<String, Room> rooms = new LinkedHashMap<>();
        Map<String, JsonObject> exits = new LinkedHashMap<>();
        Map<String, JsonElement> portals = new LinkedHashMap<>();
        for (JsonElement definition : definitions.getAsJsonArray()) {
            JsonObject data = object(definition, "房间");
            String id = text(data.get("id"), "id");
            String title = text(data.get("title"), id + ".title");
            String description = text(data.get("description"), id + ".description");
            if (rooms.putIfAbsent(id, new Room(id, title, description)) != null) {
                throw new IllegalArgumentException("房间标识重复 " + id);
            }
            if (data.has("items")) {
                loadItems(rooms.get(id), data.get("items"));
            }
            if (data.has("cookieSpawn")) {
                JsonElement marker = data.get("cookieSpawn");
                if (!marker.isJsonPrimitive() || !marker.getAsJsonPrimitive().isBoolean()) {
                    throw new IllegalArgumentException("无效的饼干生成标记 " + id);
                }
                if (marker.getAsBoolean()) {
                    rooms.get(id).allowCookie();
                }
            }
            if (data.has("destinations")) {
                portals.put(id, data.get("destinations"));
            }
            exits.put(id, object(data.get("exits"), id + ".exits"));
        }
        exits.forEach((id, links) -> connect(rooms, id, links));
        portals.forEach((id, targets) -> {
            Room portal = rooms.get(id);
            if (id.equals(startId) || portal.cookieSpawn() || !portal.directions().isEmpty() || !portal.items().isEmpty()
                    || !targets.isJsonArray() || targets.getAsJsonArray().isEmpty()) {
                throw new IllegalArgumentException("传送室配置错误 " + id);
            }
            List<Room> allowed = new ArrayList<>();
            for (JsonElement entry : targets.getAsJsonArray()) {
                String target = text(entry, id + ".destinations");
                Room room = rooms.get(target);
                if (room == null || portals.containsKey(target) || allowed.contains(room)
                        || room.directions().stream().anyMatch(dir -> room.getExit(dir) == portal)) {
                    throw new IllegalArgumentException("无效传送落点 " + target);
                }
                allowed.add(room);
            }
            portal.setDestinations(allowed);
        });
        return new CampusMap(rooms, startId);
    }

    /**
     * 读取可选的房间物品配置，重量必须是整数克。
     *
     * @param room 接收物品的房间
     * @param entries 物品数组
     */
    private static void loadItems(Room room, JsonElement entries) {
        if (!entries.isJsonArray()) {
            throw new IllegalArgumentException(room.id() + ".items 必须是数组");
        }
        for (JsonElement entry : entries.getAsJsonArray()) {
            JsonObject data = object(entry, room.id() + ".items");
            JsonElement weight = data.get("grams");
            if (weight == null || !weight.isJsonPrimitive() || !weight.getAsJsonPrimitive().isNumber()) {
                throw new IllegalArgumentException(room.id() + ".grams 必须是数字");
            }
            try {
                room.place(new Item(text(data.get("name"), "name"), text(data.get("description"), "description"),
                        weight.getAsBigDecimal().intValueExact()));
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(room.id() + ".grams 必须为有效整数", ex);
            }
        }
    }

    /**
     * 校验对象字段，避免空值或错误类型在连接房间时才暴露。
     *
     * @param value 字段值
     * @param field 出错时显示的字段
     * @return JSON 对象
     */
    private static JsonObject object(JsonElement value, String field) {
        if (value == null || !value.isJsonObject()) {
            throw new IllegalArgumentException(field + " 必须为对象");
        }
        return value.getAsJsonObject();
    }

    /**
     * 校验非空文本，不将数字或布尔值隐式转换成字符串。
     *
     * @param value 字段值
     * @param field 出错时显示的字段
     * @return 去除两端空白的文本
     */
    private static String text(JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) {
            throw new IllegalArgumentException(field + " 必须为非空文本");
        }
        return value.getAsString().strip();
    }

    /**
     * 将同一个出发房间的目标标识替换为对应的房间引用。
     *
     * @param rooms 完整的房间索引
     * @param id 出发房间标识
     * @param links 方向与目标标识的映射
     */
    private static void connect(Map<String, Room> rooms, String id, JsonObject links) {
        for (Map.Entry<String, JsonElement> entry : links.entrySet()) {
            String direction = entry.getKey();
            if (!DIRECTIONS.contains(direction)) {
                throw new IllegalArgumentException(id + " 的出口方向无效 " + direction);
            }
            String target = text(entry.getValue(), id + ".exits." + direction);
            Room destination = rooms.get(target);
            if (destination == null) {
                throw new IllegalArgumentException(id + " 的 " + direction + " 出口指向未知房间 " + target);
            }
            rooms.get(id).setExit(direction, destination);
        }
    }

    /**
     * 从指定房间按广度优先顺序遍历普通出口和传送落点。
     *
     * <p>入队时判重，闭环与多条路径汇合都只处理一次。此处仅验证拓扑，
     * 玩家当前是否有权进入要在执行移动命令时按任务状态判断。</p>
     *
     * @param start 遍历起点
     * @return 按首次到达顺序排列的只读目录
     */
    static List<Room> reachableFrom(Room start) {
        Set<Room> visited = new LinkedHashSet<>();
        ArrayDeque<Room> pending = new ArrayDeque<>();
        visited.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            for (Room next : pending.removeFirst().neighbors()) {
                if (visited.add(next)) {
                    pending.addLast(next);
                }
            }
        }
        return List.copyOf(visited);
    }

    /**
     * 获取新游戏的起点。
     *
     * @return 地图中的起始房间
     */
    public Room start() {
        return start;
    }

    /**
     * 根据存档或地图中的稳定标识查找房间。
     *
     * @param id 房间标识
     * @return 该标识对应的唯一房间实例
     * @throws IllegalArgumentException 标识不存在
     */
    public Room room(String id) {
        Room found = byId.get(id);
        if (found == null) {
            throw new IllegalArgumentException("未知房间 " + id);
        }
        return found;
    }

    /**
     * 列出校园场景，集合本身不支持增删。
     *
     * @return 按配置顺序排列的房间集合
     */
    public Collection<Room> rooms() {
        return byId.values();
    }
}
