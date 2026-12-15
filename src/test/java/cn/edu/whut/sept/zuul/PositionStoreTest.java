package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 使用真实临时数据库检查位置存储及失败路径。 */
class PositionStoreTest {
    /** 每个测试得到一个空目录，不读写玩家的实际存档。 */
    @TempDir
    Path directory;

    /** 创建独立用例，临时目录由 JUnit 注入。 */
    PositionStoreTest() {
    }

    /**
     * 首次打开中文路径时建表，无记录的玩家应得到空结果。
     *
     * @throws SQLException 首次初始化或查询失败
     */
    @Test
    void initializesMissingDirectoriesAndAnEmptyTable() throws SQLException {
        Path file = directory.resolve("校园 存档").resolve("位置 #1.sqlite");
        PositionStore store = new PositionStore(file);

        assertTrue(Files.isRegularFile(file));
        assertTrue(store.load("访客").isEmpty());
    }

    /**
     * 同名玩家只保留最后一次位置，重开数据库仍可读回每名玩家的记录。
     *
     * @throws SQLException 保存或读取失败
     */
    @Test
    void reopeningRestoresLatestPositionForEachPlayer() throws SQLException {
        Path file = directory.resolve("位置.db");
        PositionStore store = new PositionStore(file);
        store.save("O'Connor", "outside");
        store.save("小林", "theater");
        store.save("O'Connor", "lab");

        PositionStore reopened = new PositionStore(file);
        assertEquals(Optional.of("lab"), reopened.load("O'Connor"));
        assertEquals(Optional.of("theater"), reopened.load("小林"));
        assertTrue(reopened.load("o'connor").isEmpty());
    }

    /**
     * 标识无效时不覆盖已有记录。
     *
     * @param invalid 缺失或仅含空白的玩家、房间标识
     * @throws SQLException 正常读写失败
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectsMissingIdentifiersBeforeWriting(String invalid) throws SQLException {
        PositionStore store = new PositionStore(directory.resolve("save.db"));
        store.save("alice", "lab");

        assertThrows(IllegalArgumentException.class, () -> store.save(invalid, "outside"));
        assertThrows(IllegalArgumentException.class, () -> store.save("alice", invalid));
        assertThrows(IllegalArgumentException.class, () -> store.load(invalid));
        assertEquals(Optional.of("lab"), store.load("alice"));
    }

    /** 空路径和目录均不能作为数据库文件。 */
    @Test
    void rejectsMissingPathAndDirectories() {
        assertThrows(IllegalArgumentException.class, () -> new PositionStore(null));
        assertThrows(IllegalArgumentException.class, () -> new PositionStore(Path.of("")));
        assertThrows(SQLException.class, () -> new PositionStore(directory));
    }

    /**
     * 父路径已被文件占用时保留原始 I/O 异常，便于定位原因。
     *
     * @throws IOException 测试文件创建失败
     */
    @Test
    void reportsParentDirectoryFailure() throws IOException {
        Path blocked = Files.createFile(directory.resolve("occupied"));
        SQLException failure = assertThrows(SQLException.class,
                () -> new PositionStore(blocked.resolve("positions.db")));

        assertInstanceOf(IOException.class, failure.getCause());
    }

    /**
     * 读取、写入之后可立即移动文件。数据库损坏时须报告错误，不能误报为新玩家。
     *
     * @throws IOException 测试文件操作失败
     * @throws SQLException 正常存储失败
     */
    @Test
    void closesConnectionsAndReportsDamagedFiles() throws IOException, SQLException {
        Path file = directory.resolve("save.db");
        PositionStore store = new PositionStore(file);
        store.save("alice", "office");
        assertEquals(Optional.of("office"), store.load("alice"));

        Path backup = Files.move(file, directory.resolve("backup.db"));
        Files.writeString(file, "This is not a SQLite database.");
        assertThrows(SQLException.class, () -> store.load("alice"));
        assertThrows(SQLException.class, () -> store.save("alice", "outside"));
        assertThrows(SQLException.class, () -> new PositionStore(file));
        assertEquals(Optional.of("office"), new PositionStore(backup).load("alice"));
    }
}
