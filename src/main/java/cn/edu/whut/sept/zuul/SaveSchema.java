package cn.edu.whut.sept.zuul;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** 初始化自动进度表，并将旧版单手动档升级为三个独立槽位。 */
final class SaveSchema {
    /** 仅在打开数据库时执行迁移。 */
    private SaveSchema() {
    }

    /**
     * 在独立连接上执行可重复的升级。旧版的玩家名是手动档唯一主键，
     * 升级时将它改为玩家名和槽号组成的复合主键。旧进度只迁入一号槽。
     * 迁移和复制在同一事务内完成，复制失败时旧表及原始数据仍可恢复。
     *
     * @param connection 调用方创建并负责关闭的连接
     * @throws SQLException 升级未成功提交
     */
    static void install(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try (Statement sql = connection.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS player_positions (
                        player TEXT PRIMARY KEY NOT NULL,
                        room_id TEXT NOT NULL,
                        progress TEXT,
                        saved_at INTEGER
                    )
                    """);
            if (!exists(sql, "SELECT 1 FROM pragma_table_info('player_positions') WHERE name = 'progress'")) {
                sql.executeUpdate("ALTER TABLE player_positions ADD COLUMN progress TEXT");
            }
            if (!exists(sql, "SELECT 1 FROM pragma_table_info('player_positions') WHERE name = 'saved_at'")) {
                sql.executeUpdate("ALTER TABLE player_positions ADD COLUMN saved_at INTEGER");
            }
            boolean legacy = exists(sql, "SELECT 1 FROM pragma_table_info('manual_saves')")
                    && !exists(sql, "SELECT 1 FROM pragma_table_info('manual_saves') WHERE name = 'slot'");
            // 仅通过是否已有槽号来识别旧表，避免下次启动把三个槽位重新合并。
            if (legacy) {
                sql.executeUpdate("ALTER TABLE manual_saves RENAME TO legacy_manual_saves");
            }
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS manual_saves (
                        player TEXT NOT NULL,
                        slot INTEGER NOT NULL CHECK(slot BETWEEN 1 AND 3),
                        room_id TEXT NOT NULL,
                        progress TEXT NOT NULL,
                        saved_at INTEGER,
                        PRIMARY KEY (player, slot)
                    )
                    """);
            if (legacy) {
                // 旧表没有时间戳，以 NULL 保留未知值，不能将升级时间当成手动保存时间。
                sql.executeUpdate("""
                        INSERT INTO manual_saves(player, slot, room_id, progress)
                        SELECT player, 1, room_id, progress FROM legacy_manual_saves
                        """);
                sql.executeUpdate("DROP TABLE legacy_manual_saves");
            }
            // 字号属于玩家，不随手动快照回滚，也不随新游戏清空。
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS player_settings (
                        player TEXT PRIMARY KEY NOT NULL,
                        font_size INTEGER NOT NULL CHECK(font_size IN (14, 16, 18))
                    )
                    """);
            connection.commit();
        } catch (SQLException failure) {
            connection.rollback();
            throw failure;
        }
    }

    /**
     * 检查数据库结构。
     *
     * @param statement 当前事务的语句
     * @param query 固定的元数据查询
     * @return 是否返回至少一行
     * @throws SQLException 无法读取数据库结构
     */
    private static boolean exists(Statement statement, String query) throws SQLException {
        try (ResultSet rows = statement.executeQuery(query)) {
            return rows.next();
        }
    }
}
