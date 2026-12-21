package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** 通过真实的 TCP 回环连接验证协议帧、在线状态与 SQLite 存储之间的协作。 */
@Timeout(30)
class GameServerTest {
    /** 每个测试独享存档，只有重启用例中的两次启动共用同一文件。 */
    @TempDir
    Path directory;

    /** 创建独立测试实例，由 JUnit 注入临时目录。 */
    GameServerTest() {
    }

    /**
     * 加入、移动和退出会刷新所有在线玩家的视图，同时保留各自的当前位置和出口。
     *
     * @throws Exception 临时存档、服务启动或通信失败
     */
    @Test
    void broadcastsSharedPositionsWithEachPlayersOwnRoom() throws Exception {
        try (GameServer server = startServer(); Client alice = new Client(server.port(), "alice")) {
            GameSnapshot first = alice.expect("outside", Map.of("alice", "outside"));
            assertEquals("校园正门", first.roomTitle());
            assertEquals(Map.of("south", "lab", "east", "theater", "west", "pub"), first.exits());
            assertEquals("south", first.directionTo("lab"));
            assertEquals("", first.directionTo("office"));
            assertEquals(Set.of("east", "west", "south"), Set.copyOf(first.directions()));

            try (Client bob = new Client(server.port(), "bob")) {
                Map<String, String> joined = Map.of("alice", "outside", "bob", "outside");
                bob.expect("outside", joined);
                alice.expect("outside", joined);

                alice.send("go south");
                Map<String, String> moved = Map.of("alice", "lab", "bob", "outside");
                GameSnapshot lab = alice.expect("lab", moved);
                assertEquals("计算机实验室", lab.roomTitle());
                assertEquals(Set.of("north", "east"), Set.copyOf(lab.directions()));
                bob.expect("outside", moved);

                bob.send("go west");
                Map<String, String> split = Map.of("alice", "lab", "bob", "pub");
                GameSnapshot pub = bob.expect("pub", split);
                assertEquals("north", pub.directionTo("portal"));
                assertTrue(PuzzleCommands.boundary(pub.flags(), pub.exits().get("south")).contains("已锁"));
                assertEquals("", pub.directionTo("lab"));
                alice.expect("lab", split);

                bob.send("quit");
                alice.expect("lab", Map.of("alice", "lab"));
            }
        }
    }

    /**
     * 帮助及错误只回给请求者。观察者读到的下一帧必须是有效移动后的快照。
     *
     * @throws Exception 临时存档、服务启动或通信失败
     */
    @Test
    void helpAndInvalidInputStayPrivateAndDoNotMoveThePlayer() throws Exception {
        try (GameServer server = startServer(); Client alice = new Client(server.port(), "alice")) {
            alice.expect("outside", Map.of("alice", "outside"));
            try (Client bob = new Client(server.port(), "bob")) {
                Map<String, String> joined = Map.of("alice", "outside", "bob", "outside");
                alice.expect("outside", joined);
                bob.expect("outside", joined);
                bob.send("help");
                assertTrue(bob.expect("outside", joined).message().contains("go"));
                for (String invalid : List.of("", "unknown", "go", "go north", "quit now")) {
                    bob.send(invalid);
                    assertFalse(bob.expect("outside", joined).message().isBlank(), invalid);
                }

                // 发送真实移动作为顺序边界，避免用短超时猜测是否收到多余广播。
                bob.send("go east");
                Map<String, String> moved = Map.of("alice", "outside", "bob", "theater");
                alice.expect("outside", moved);
                bob.expect("theater", moved);
            }
        }
    }

    /**
     * 拒绝同名连接后保留原连接，不能误删已在线的同名玩家。
     *
     * @throws Exception 临时存档、服务启动或通信失败
     */
    @Test
    void duplicateNameIsRejectedAndClosedWithoutReplacingOriginalClient() throws Exception {
        try (GameServer server = startServer(); Client owner = new Client(server.port(), "alice")) {
            owner.expect("outside", Map.of("alice", "outside"));
            try (Client duplicate = new Client(server.port(), "alice")) {
                GameSnapshot refusal = duplicate.read();
                assertTrue(refusal.finished());
                assertFalse(refusal.message().isBlank());
                assertNull(duplicate.input.readLine(), "拒绝重复名后应关闭该连接");
            }
            owner.send("go east");
            owner.expect("theater", Map.of("alice", "theater"));
        }
    }

    /**
     * 直接关闭连接时，同伴应看到离场。新服务器使用同一文件恢复位置，不恢复已断开的会话。
     *
     * @throws Exception 临时存档、服务启动或通信失败
     */
    @Test
    void abruptDisconnectRemovesPresenceAndRestartRestoresPosition() throws Exception {
        try (GameServer server = startServer(); Client observer = new Client(server.port(), "bob")) {
            observer.expect("outside", Map.of("bob", "outside"));
            try (Client player = new Client(server.port(), "小林")) {
                Map<String, String> joined = Map.of("bob", "outside", "小林", "outside");
                player.expect("outside", joined);
                observer.expect("outside", joined);
                player.send("go south");
                Map<String, String> moved = Map.of("bob", "outside", "小林", "lab");
                player.expect("lab", moved);
                observer.expect("outside", moved);
            }
            observer.expect("outside", Map.of("bob", "outside"));
        }

        try (GameServer restarted = startServer(); Client player = new Client(restarted.port(), "小林")) {
            player.expect("lab", Map.of("小林", "lab"));
            player.send("go east");
            player.expect("office", Map.of("小林", "office"));
        }
    }

    /**
     * 两个窗口先后发出拾取请求，位置共享，物品和手动进度各自保存。
     * 先发两条命令再消费回执，避免人为规定服务器处理次序。
     *
     * @throws Exception 真实回环连接或存档失败
     */
    @Test
    void overlappingPickupAndSaveStayPrivateAfterReconnect() throws Exception {
        Map<String, String> both = Map.of("alice", "outside", "bob", "outside");
        try (GameServer server = startServer(); Client alice = new Client(server.port(), "alice")) {
            alice.expect("outside", Map.of("alice", "outside"));
            try (Client bob = new Client(server.port(), "bob")) {
                alice.expect("outside", both);
                bob.expect("outside", both);
                alice.send("take lamp");
                bob.send("take lamp");
                for (Client client : List.of(alice, bob)) {
                    var items = client.expect("outside", both).inventory();
                    assertEquals(List.of("lamp"), items.carried().stream().map(Item::name).toList());
                    assertFalse(items.ground().stream().anyMatch(item -> item.name().equals("lamp")));
                }
                alice.send("save 2");
                bob.send("drop lamp");
                assertTrue(alice.expect("outside", both).saves().slots().get(1).occupied());
                assertTrue(bob.expect("outside", both).inventory().carried().isEmpty());
            }
            alice.expect("outside", Map.of("alice", "outside"));
            try (Client returned = new Client(server.port(), "bob")) {
                GameSnapshot owner = alice.expect("outside", both);
                GameSnapshot guest = returned.expect("outside", both);
                assertEquals(1, owner.inventory().carried().size());
                assertTrue(guest.inventory().carried().isEmpty());
                assertFalse(guest.saves().slots().get(1).occupied());
                assertEquals(1, guest.inventory().ground().stream()
                        .filter(item -> item.name().equals("lamp")).count());
            }
        }
    }

    /**
     * 在操作系统分配的端口上启动独立服务器。
     *
     * @return 已启动的服务器，由测试的资源块负责关闭
     * @throws Exception 数据库初始化或服务启动失败
     */
    private GameServer startServer() throws Exception {
        GameServer server = new GameServer(0, new PositionStore(directory.resolve("positions.db")));
        server.start();
        return server;
    }

    /** 客户端仅按协议发送文本、读取单行 JSON，不依赖生产客户端的解析实现。 */
    private static final class Client implements AutoCloseable {
        /** 连接或接收一帧的最长等待毫秒数。 */
        private static final int TIMEOUT_MS = 5000;
        /** 用于读取服务器快照的 JSON 解析器。 */
        private static final Gson JSON = new Gson();
        /** 对端应在每一帧标明的本机玩家名。 */
        private final String name;
        /** 每个客户端独立建立的回环连接。 */
        private final Socket socket = new Socket();
        /** 按行读取 UTF-8 快照。 */
        private final BufferedReader input;
        /** 按行写入 UTF-8 玩家名和命令。 */
        private final Writer output;

        /**
         * 连接后立即发送玩家名，交给用例检查首帧或拒绝消息。
         *
         * @param port 已启动的服务器端口
         * @param name 本次连接申报的玩家名
         * @throws IOException 无法连接或无法发送玩家名
         */
        Client(int port, String name) throws IOException {
            this.name = name;
            try {
                socket.connect(new InetSocketAddress("127.0.0.1", port), TIMEOUT_MS);
                socket.setSoTimeout(TIMEOUT_MS);
                input = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
                output = new OutputStreamWriter(socket.getOutputStream(), UTF_8);
                send(name);
            } catch (IOException failure) {
                socket.close();
                throw failure;
            }
        }

        /**
         * 写入一行并立即发送，允许测试空行。
         *
         * @param line 玩家名或原始命令
         * @throws IOException 写入失败
         */
        void send(String line) throws IOException {
            output.write(line + "\n");
            output.flush();
        }

        /**
         * 消费且只消费下一帧，防止跳过意外的多余消息。
         *
         * @return 服务端返回的快照
         * @throws IOException 网络异常或读取超时
         */
        GameSnapshot read() throws IOException {
            String line = input.readLine();
            assertNotNull(line, () -> name + " 在收到预期帧之前断开");
            GameSnapshot frame = JSON.fromJson(line, GameSnapshot.class);
            assertNotNull(frame, line);
            return frame;
        }

        /**
         * 核对下一帧的收件人、当前位置和完整在线位置表。
         *
         * @param room 客户端本人的房间标识
         * @param positions 全部在线玩家的位置
         * @return 已校验的快照，供测试检查其他字段
         * @throws IOException 网络异常或读取超时
         */
        GameSnapshot expect(String room, Map<String, String> positions) throws IOException {
            GameSnapshot frame = read();
            assertFalse(frame.finished(), frame.message());
            assertEquals(name, frame.player());
            assertEquals(room, frame.roomId());
            assertEquals(positions, frame.positions());
            return frame;
        }

        /**
         * 关闭底层连接，包括与其关联的输入、输出流。
         *
         * @throws IOException 关闭客户端连接失败
         */
        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
