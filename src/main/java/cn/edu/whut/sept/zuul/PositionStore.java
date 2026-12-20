package cn.edu.whut.sept.zuul;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * 将每名玩家的位置、历史、物品进度和显示偏好保存到 SQLite。
 * 每位玩家有一个自动档和三个手动档，所有槽位引用同一份独立的字号设置。
 * {@link #resume} 延续自动进度，{@link #newGame} 重置自动档并保留手动档。
 * 每次操作独立打开和关闭连接，调用者无需关闭此对象。
 * 房间标识由地图定义，读取方负责检查房间在当前地图中是否存在。
 */
public final class PositionStore {
    /** 仅存放稳定标识，避免序列化房间之间的循环引用。 */
    private static final Gson JSON = new Gson();

    /**
     * 数据库中的返回栈和物品状态。
     *
     * @param history 以地图标识表示的路径
     * @param story 主线调查记录
     * @param journey 探索记录，第三日存档中缺失
     * @param inventory 物品快照，旧存档中缺失
     */
    private record Progress(List<String> history, Inventory inventory, Journey journey, Story story) {
    }

    /** 指向同一数据库文件的绝对地址，URI 编码可保护路径中的特殊字符。 */
    private final String jdbcUrl;

    /**
     * 创建缺失的父目录和位置表，保留同一文件中的已有记录。
     *
     * @param file SQLite 数据库文件路径
     * @throws IllegalArgumentException 文件路径为 null 或空白
     * @throws SQLException 父目录创建失败或数据库无法初始化
     */
    public PositionStore(Path file) throws SQLException {
        if (file == null || file.toString().isBlank()) {
            throw new IllegalArgumentException("请指定数据库文件路径");
        }
        Path database = file.toAbsolutePath().normalize();
        Path directory = database.getParent();
        if (directory == null || Files.isDirectory(database)) {
            throw new SQLException("数据库路径不能是目录");
        }
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new SQLException("无法创建存档目录", exception);
        }
        jdbcUrl = "jdbc:sqlite:" + database.toUri().toASCIIString();
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            SaveSchema.install(connection);
        }
    }

    /**
     * 为指定玩家恢复位置。无法解析的旧房间会阻止启动，以免覆盖存档。
     *
     * @param player 玩家标识
     * @param map 当前地图
     * @return 每次成功操作后保存进度的独立会话
     * @throws SQLException 读取进度失败
     * @throws IllegalArgumentException 玩家标识或存档中的房间无效
     */
    public GameEngine resume(String player, CampusMap map) throws SQLException {
        requireId(player, "玩家");
        return session(restore(player, map, 0).orElseThrow(), map);
    }

    /**
     * 开启新冒险，只替换该玩家的自动进度。调用方应先确认覆盖意图。
     * 只有初始位置和新一局的随机物品共同保存成功，才向界面返回新的会话。
     *
     * @param player 玩家名
     * @param map 新游戏使用的地图
     * @return 从起点开始的游戏
     * @throws IllegalArgumentException 玩家名为空
     * @throws SQLException 初始进度写入失败
     */
    public GameEngine newGame(String player, CampusMap map) throws SQLException {
        requireId(player, "玩家");
        Player start = new Player(player, map.start(), List.of(), Inventory.spawn(map, new Random()));
        saveProgress(start);
        return session(start, map);
    }

    /**
     * 绑定本局玩家的进度和存档。
     *
     * @param restored 当前进度
     * @param map 本局地图
     * @return 可存取进度的会话
     */
    private GameEngine session(Player restored, CampusMap map) {
        String player = restored.name();
        return new GameEngine(restored, CommandRegistry.standard(), next -> {
            try {
                saveProgress(next);
            } catch (SQLException failure) {
                throw new IOException("无法写入游戏进度", failure);
            }
        }, new ManualSlot() {
            /**
             * 在同一事务内检查并更新目标手动档，保留无法读取的旧数据。
             *
             * @param slot 手动档编号，范围为 1 至 3
             * @param next 玩家确认保存的进度
             * @throws IOException 原档无法恢复或数据库写入失败
             */
            @Override
            public void write(int slot, Player next) throws IOException {
                try {
                    writeManual(slot, next, map);
                } catch (SQLException | IllegalArgumentException ex) {
                    throw new IOException("无法保存手动进度", ex);
                }
            }

            /**
             * 按本局玩家名和地图还原指定手动档。
             *
             * @param slot 要读取的手动档编号
             * @return 还原后的玩家，槽位未使用时返回空结果
             * @throws IOException 查询失败或存档无法在本局地图上恢复
             */
            @Override
            public Optional<Player> read(int slot) throws IOException {
                try {
                    return restore(player, map, slot);
                } catch (SQLException | IllegalArgumentException ex) {
                    throw new IOException("无法读取手动进度", ex);
                }
            }

            /**
             * 查询当前玩家的档案摘要，单个坏档仍标记为已占用。
             *
             * @return 字号、自动档及三个手动档的状态
             * @throws IOException 无法查询存档列表
             */
            @Override
            public SaveView view() throws IOException {
                try {
                    return summaries(player, map);
                } catch (SQLException ex) {
                    throw new IOException("存档列表不可用", ex);
                }
            }

            /**
             * 按玩家名新增或更新字号设置，各槽位共用该偏好。
             *
             * @param size 经引擎校验的字号
             * @throws IOException 数据库无法保存设置
             */
            @Override
            public void setFontSize(int size) throws IOException {
                String sql = """
                        INSERT INTO player_settings(player, font_size) VALUES (?, ?)
                        ON CONFLICT(player) DO UPDATE SET font_size = excluded.font_size
                        """;
                try (var connection = DriverManager.getConnection(jdbcUrl);
                        var statement = connection.prepareStatement(sql)) {
                    statement.setString(1, player);
                    statement.setInt(2, size);
                    statement.executeUpdate();
                } catch (SQLException ex) {
                    throw new IOException("无法保存字号", ex);
                }
            }

            /**
             * 说明本地数据库中手动档的保留范围。
             *
             * @return 重启后仍可读档的提示
             */
            @Override
            public String scope() {
                return "可跨次启动读取";
            }
        }, GameEngine::now);
    }

    /**
     * 自动进度与手动存档使用相同的编码。
     *
     * @param player 当前玩家
     * @return 数据库进度字段
     */
    private static String encode(Player player) {
        Progress data = new Progress(player.history().stream().map(Room::id).toList(), player.inventory(),
                player.journey(), player.story());
        return JSON.toJson(data);
    }

    /**
     * 把循环引用的房间图转换为稳定标识。
     *
     * @param player 最新玩家进度
     * @throws SQLException 提交失败
     */
    private void saveProgress(Player player) throws SQLException {
        writeAuto(player.name(), player.room().id(), encode(player));
    }

    /**
     * 同一次查询读取当前位置和历史，损坏的存档不能被静默覆盖。
     *
     * @param player 玩家名
     * @param map 当前地图
     * @param slot 0 表示自动档，1 至 3 表示手动档
     * @return 已验证的玩家，手动档尚不存在时返回空
     * @throws SQLException 查询失败
     */
    private Optional<Player> restore(String player, CampusMap map, int slot) throws SQLException {
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            return restore(connection, player, map, slot);
        }
    }

    /**
     * 使用调用者的连接读取存档。
     *
     * <p>空手动档返回空结果。已有手动档必须能完整恢复，不能使用自动档的
     * 旧版迁移逻辑重新生成物品。保存前的检查和真正读档走同一条路径。</p>
     *
     * @param connection 当前数据库连接
     * @param player 玩家名
     * @param map 当前地图
     * @param slot 自动档为 0，手动档为 1 至 3
     * @return 完整进度或未占用的手动档
     * @throws SQLException 查询失败
     */
    private Optional<Player> restore(Connection connection, String player, CampusMap map, int slot)
            throws SQLException {
        String sql = slot != 0 ? "SELECT room_id, progress FROM manual_saves WHERE player = ? AND slot = ?"
                : "SELECT room_id, progress FROM player_positions WHERE player = ?";
        Room room = map.start();
        List<Room> history = List.of();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            if (slot != 0) {
                statement.setInt(2, slot);
            }
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    room = map.room(result.getString(1));
                    String raw = result.getString(2);
                    if (raw != null) {
                        Progress data = decode(raw);
                        history = data.history().stream().map(map::room).toList();
                        if (data.inventory() != null) {
                            return Optional.of(unpack(player, map, room, history, data));
                        }
                    }
                    if (slot != 0) {
                        throw new IllegalArgumentException("手动存档不完整");
                    }
                } else if (slot != 0) {
                    return Optional.empty();
                }
            }
        }
        // 第一次开启或升级旧存档时固定随机位置，即使只查看后退出也不会重新生成。
        Player initial = new Player(player, room, history, Inventory.spawn(map, new Random()));
        saveProgress(initial);
        return Optional.of(initial);
    }

    /**
     * 还原玩家，校验地图、主线及首次通关成绩。
     *
     * @param player 玩家名
     * @param map 本局地图
     * @param room 位置
     * @param history 经过地图解析的返回路径
     * @param data 存档内容
     * @return 已校验的游戏状态
     */
    private static Player unpack(String player, CampusMap map, Room room, List<Room> history, Progress data) {
        if (data.inventory() == null) {
            throw new IllegalArgumentException("存档缺少物品");
        }
        data.inventory().validate(map);
        Journey journey = data.journey() == null ? Journey.from(room, history) : data.journey();
        journey.visited().forEach(map::room);
        Story story = data.story() == null ? new Story() : data.story();
        if (story.done().contains(Story.Flag.RESTORED) != (journey.ending() != null)) {
            throw new IllegalArgumentException("任务和结算不一致");
        }
        return new Player(player, room, history, data.inventory(), journey, story);
    }

    /**
     * 在同一次查询中读取四个槽位和显示设置。完整性检查与真正读档时相同，
     * 但不初始化缺失进度，也不改变当前游戏。某一档损坏时，仍展示其他档的摘要。
     *
     * @param player 本地玩家名
     * @param map 当前地图
     * @return 按槽位排列的存档摘要
     * @throws SQLException 查询失败
     */
    private SaveView summaries(String player, CampusMap map) throws SQLException {
        String sql = """
                SELECT 0, room_id, progress, saved_at, COALESCE(font_size, 14)
                FROM player_positions LEFT JOIN player_settings USING(player) WHERE player = ?
                UNION ALL
                SELECT slot, room_id, progress, saved_at, NULL FROM manual_saves WHERE player = ?
                """;
        Map<Integer, SaveView.Slot> entries = new HashMap<>();
        String error = "";
        int size = 14;
        try (var connection = DriverManager.getConnection(jdbcUrl);
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            statement.setString(2, player);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int number = rows.getInt(1);
                    if (number == 0) {
                        size = rows.getInt(5);
                    }
                    try {
                        Room room = map.room(rows.getString(2));
                        Progress data = decode(rows.getString(3));
                        List<Room> history = data.history().stream().map(map::room).toList();
                        Player saved = unpack(player, map, room, history, data);
                        long time = rows.getLong(4);
                        entries.put(number, SaveView.Slot.of(number, saved, rows.wasNull() ? null : time));
                    } catch (IllegalArgumentException damaged) {
                        // 保留占用标记，避免界面把损坏的旧记录当成可以直接覆盖的空档。
                        entries.put(number, new SaveView.Slot(number, true, false, "无法读取", "请检查存档", ""));
                        error = "部分存档无法读取，原数据已保留。";
                    }
                }
            }
        }
        if (!entries.containsKey(0)) {
            error = "找不到自动存档，请重新打开游戏。";
        }
        return SaveView.of(size, entries, error);
    }

    /**
     * 兼容只有历史的早期数据，拒绝损坏的进度。
     *
     * @param raw 存档文本
     * @return 可供恢复的进度
     */
    private static Progress decode(String raw) {
        try {
            Progress data = JSON.fromJson(raw, Progress.class);
            if (data == null || data.history() == null) {
                throw new IllegalArgumentException("存档缺少返回路径");
            }
            // 只有早期的纯路径档允许重建物品。已有剧情或旅程时重建会覆盖任务和结算。
            if (data.inventory() == null && (data.story() != null || data.journey() != null)) {
                throw new IllegalArgumentException("已有任务或旅程的存档缺少物品");
            }
            return data;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("存档格式无效", ex);
        }
    }

    /**
     * 重设为只有位置的存档，清除旧返回路径。
     *
     * @param player 玩家标识，区分大小写并保留原文
     * @param roomId 所在房间的唯一标识
     * @throws IllegalArgumentException 任一标识为 null 或空白
     * @throws SQLException 数据库无法写入
     */
    public void save(String player, String roomId) throws SQLException {
        requireId(player, "玩家");
        requireId(roomId, "房间");
        writeAuto(player, roomId, null);
    }

    /**
     * 仅在目标为空或能正常恢复时覆盖手动档。
     *
     * <p>桌面摘要可能过期，控制台也能直接发送保存命令。这里在同一事务
     * 内读取目标槽位并写入，不依赖窗口状态，也不会因旁边的坏档拒绝保存。</p>
     *
     * @param slot 手动档编号
     * @param next 待写入的玩家进度
     * @param map 当前地图
     * @throws SQLException 事务失败
     */
    private void writeManual(int slot, Player next, CampusMap map) throws SQLException {
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            connection.setAutoCommit(false);
            try {
                // 读取仅用于验证旧数据。实际写入的始终是调用者刚确认的玩家快照。
                restore(connection, next.name(), map, slot);
                write(connection, next.name(), next.room().id(), encode(next), slot);
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                connection.rollback();
                throw failure;
            }
        }
    }

    /**
     * 写入一份自动存档或兼容早期的纯位置记录。
     *
     * @param player 玩家名
     * @param roomId 当前位置
     * @param data 完整进度，纯位置模式下为空
     * @throws SQLException 写入失败
     */
    private void writeAuto(String player, String roomId, String data) throws SQLException {
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            write(connection, player, roomId, data, 0);
        }
    }

    /**
     * 单条语句提交新位置、进度和保存时刻，保证失败时三者均不变。
     * 数据库中统一写入自 Unix 纪元起的毫秒值，显示时由 {@link SaveView} 转换为本地时间。
     *
     * @param player 玩家名
     * @param roomId 当前房间
     * @param connection 调用方管理的连接
     * @param slot 0 表示自动档，1 至 3 表示手动档
     * @param data 进度 JSON 或空值
     * @throws SQLException 写入失败
     */
    private static void write(Connection connection, String player, String roomId, String data, int slot)
            throws SQLException {
        String sql = slot == 0 ? """
                INSERT INTO player_positions(player, room_id, progress, saved_at) VALUES (?, ?, ?, ?)
                ON CONFLICT(player) DO UPDATE SET room_id = excluded.room_id,
                    progress = excluded.progress, saved_at = excluded.saved_at
                """ : """
                INSERT INTO manual_saves(player, room_id, progress, saved_at, slot) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(player, slot) DO UPDATE SET room_id = excluded.room_id,
                    progress = excluded.progress, saved_at = excluded.saved_at
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            statement.setString(2, roomId);
            statement.setString(3, data);
            statement.setLong(4, System.currentTimeMillis());
            if (slot != 0) {
                statement.setInt(5, slot);
            }
            statement.executeUpdate();
        }
    }

    /**
     * 查询指定玩家上次保存的房间。
     *
     * @param player 保存位置时使用的玩家标识
     * @return 最近保存的房间标识，玩家从未保存时为空
     * @throws IllegalArgumentException 玩家标识为 null 或空白
     * @throws SQLException 数据库无法读取
     */
    public Optional<String> load(String player) throws SQLException {
        requireId(player, "玩家");
        String sql = "SELECT room_id FROM player_positions WHERE player = ?";
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(result.getString(1)) : Optional.empty();
            }
        }
    }

    /**
     * 在访问数据库之前排除缺失的标识。
     *
     * @param value 待检查的标识
     * @param field 用于指出错误字段的名称
     * @throws IllegalArgumentException 标识为 null 或空白
     */
    private static void requireId(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + "标识不能为空");
        }
    }
}
