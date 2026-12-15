package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * 将每名玩家最近一次保存的房间标识写入 SQLite。
 * 每次操作独立打开和关闭连接，调用者无需关闭此对象。
 * 房间标识由地图定义，读取方负责检查房间在当前地图中是否存在。
 */
public final class PositionStore {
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
        if (Files.isDirectory(database)) {
            throw new SQLException("数据库路径不能是目录");
        }
        try {
            Files.createDirectories(database.getParent());
        } catch (IOException exception) {
            throw new SQLException("无法创建存档目录", exception);
        }
        jdbcUrl = "jdbc:sqlite:" + database.toUri().toASCIIString();
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
                Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS player_positions (
                        player TEXT PRIMARY KEY NOT NULL,
                        room_id TEXT NOT NULL
                    )
                    """);
        }
    }

    /**
     * 为指定玩家恢复位置。无法解析的旧房间会阻止启动，以免覆盖存档。
     *
     * @param player 玩家标识
     * @param map 当前地图
     * @return 每次移动时保存位置的独立会话
     * @throws SQLException 读取进度失败
     * @throws IllegalArgumentException 玩家标识或存档中的房间无效
     */
    public GameEngine resume(String player, CampusMap map) throws SQLException {
        Room start = load(player).map(map::room).orElse(map.start());
        return new GameEngine(start, CommandRegistry.standard(), id -> {
            try {
                save(player, id);
            } catch (SQLException failure) {
                throw new IOException("无法写入位置", failure);
            }
        });
    }

    /**
     * 使用一条原子写入语句新增或替换指定玩家的位置。
     *
     * @param player 玩家标识，区分大小写并保留原文
     * @param roomId 所在房间的唯一标识
     * @throws IllegalArgumentException 任一标识为 null 或空白
     * @throws SQLException 数据库无法写入
     */
    public void save(String player, String roomId) throws SQLException {
        requireId(player, "玩家");
        requireId(roomId, "房间");
        String sql = """
                INSERT INTO player_positions(player, room_id) VALUES (?, ?)
                ON CONFLICT(player) DO UPDATE SET room_id = excluded.room_id
                """;
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            statement.setString(2, roomId);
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
