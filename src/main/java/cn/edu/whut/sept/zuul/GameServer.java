package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 本机多人原型。加入、执行和退出按顺序更新在线表。每个连接独立收发，
 * 网络写入在锁外完成，避免某个窗口暂停读取时阻塞所有玩家。
 */
public final class GameServer implements AutoCloseable {
    /** 将面向单个玩家的快照编码成单行 JSON。 */
    private static final Gson JSON = new Gson();
    /** 仅在本机回环地址接受连接。 */
    private final ServerSocket listener;
    /** 登录时恢复进度，移动时保存。 */
    private final PositionStore store;
    /** 共用校验过的校园拓扑。 */
    private final CampusMap map = CampusMap.standard();
    /** 控制正在等待名称的连接以及已登录的连接。 */
    private final Set<Socket> sockets = new HashSet<>();
    /** 在线名称与个人会话一一对应。 */
    private final Map<String, Peer> online = new HashMap<>();
    /** 负责接受连接、读取命令和发送快照。 */
    private final ExecutorService workers = Executors.newCachedThreadPool();
    /** 只允许启动一次接收循环。 */
    private boolean started;

    /**
     * 创建服务器。端口为零时由系统选择可用端口。
     *
     * @param port 本机监听端口
     * @param store 服务器持有的位置存储
     * @throws IOException 端口不可用
     */
    public GameServer(int port, PositionStore store) throws IOException {
        this.store = store;
        listener = new ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"));
    }

    /**
     * 读取绑定后的实际端口。
     *
     * @return 客户端应连接的端口
     */
    public int port() {
        return listener.getLocalPort();
    }

    /** 在后台接受连接。 */
    public synchronized void start() {
        if (started || listener.isClosed()) {
            throw new IllegalStateException("Server already started or closed");
        }
        started = true;
        workers.execute(this::acceptClients);
    }

    /** 接受回环连接，关闭监听套接字会唤醒阻塞的 accept。 */
    private void acceptClients() {
        try {
            while (!listener.isClosed()) {
                Socket socket = listener.accept();
                synchronized (this) {
                    if (listener.isClosed() || sockets.size() >= 16) {
                        disconnect(socket);
                    } else {
                        sockets.add(socket);
                        workers.execute(() -> readCommands(socket));
                    }
                }
            }
        } catch (IOException ex) {
            if (!listener.isClosed()) {
                System.err.println("Server stopped: " + ex.getMessage());
                close();
            }
        }
    }

    /**
     * 第一行是名称，之后每行是一条命令。读到 EOF 时清理在线状态。
     *
     * @param socket 本次连接
     */
    private void readCommands(Socket socket) {
        Peer peer = null;
        try {
            socket.setSoTimeout(10000);
            BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            String name = input.readLine();
            if (name == null) {
                return;
            }
            socket.setSoTimeout(0);
            peer = join(socket, name);
            if (peer == null) {
                return;
            }
            String line;
            while ((line = input.readLine()) != null && execute(peer, line)) {
                // 读操作不持有服务器锁，下一条命令到达后再进入同步区。
            }
        } catch (IOException ex) {
            // 客户端关闭或连接失效时，统一在 finally 释放位置和套接字。
        } finally {
            if (peer == null) {
                release(socket);
            } else {
                leave(peer);
            }
        }
    }

    /**
     * 原子地校验名称、恢复位置并加入大厅。拒绝帧只发给申请者。
     *
     * @param socket 客户端连接
     * @param name 玩家名
     * @return 新会话，拒绝时为 null
     * @throws IOException 无法发送拒绝信息
     */
    private synchronized Peer join(Socket socket, String name) throws IOException {
        if (listener.isClosed()) {
            return null;
        }
        String problem;
        if (!name.matches("[\\p{L}\\p{N}_-]{1,16}")) {
            problem = "请使用 1 至 16 个字母、汉字、数字、下划线或短横线。";
        } else if (online.containsKey(name)) {
            problem = "该名字已经在线，请换一个名字。";
        } else {
            try {
                Peer peer = new Peer(name, socket, store.resume(name, map));
                online.put(name, peer);
                workers.execute(() -> writeFrames(peer));
                broadcast(peer, "已连接 · " + peer.room().title() + "\n" + peer.engine.state().player().story().briefing(),
                        name + " 加入了探索。");
                return peer;
            } catch (SQLException | IllegalArgumentException ex) {
                problem = "位置读取失败，请检查存档与地图。";
            }
        }
        GameSnapshot rejection = new GameSnapshot("", "", "无法加入", List.of(), Map.of(), problem, true, Set.of());
        socket.getOutputStream().write((JSON.toJson(rejection) + "\n").getBytes(UTF_8));
        return null;
    }

    /**
     * 只有已提交的移动才广播给其他玩家。
     *
     * @param peer 当前会话
     * @param line 命令行
     * @return 是否继续读取
     */
    private synchronized boolean execute(Peer peer, String line) {
        if (listener.isClosed()) {
            return false;
        }
        Room before = peer.room();
        CommandResult result = peer.engine.execute(line);
        if (result.finished()) {
            return false;
        }
        if (before != result.room()) {
            String destination = result.room().title();
            String notice = result.message().equals(result.room().getLongDescription())
                    ? "到达 " + destination : result.message().lines().findFirst().orElse(destination);
            broadcast(peer, notice + " · 已保存", peer.name + " 到达 " + destination);
        } else {
            peer.send(result.message(), false);
        }
        return true;
    }

    /**
     * 为每名接收者生成包含其本人出口的快照。
     *
     * @param actor 触发事件的玩家
     * @param own 本人看到的反馈
     * @param other 同伴看到的反馈
     */
    private void broadcast(Peer actor, String own, String other) {
        online.values().forEach(peer -> peer.send(peer == actor ? own : other, false));
    }

    /**
     * 离场快照不再包含已离开的玩家。写线程负责发完最后一帧后关闭连接。
     *
     * @param peer 离开的会话
     */
    private synchronized void leave(Peer peer) {
        if (online.remove(peer.name, peer) && !listener.isClosed()) {
            peer.send("已退出游戏。", true);
            broadcast(peer, "", peer.name + " 离开了探索。");
        }
    }

    /**
     * 顺序写出已确认的状态。慢连接有独立的有界队列。
     *
     * @param peer 目标会话
     */
    private void writeFrames(Peer peer) {
        try (Writer output = new OutputStreamWriter(peer.socket.getOutputStream(), UTF_8)) {
            while (true) {
                GameSnapshot frame = peer.frames.take();
                output.write(JSON.toJson(frame));
                output.write('\n');
                output.flush();
                if (frame.finished()) {
                    break;
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            // 对端提前关闭时，释放连接会让读线程同步退出。
        } finally {
            release(peer.socket);
        }
    }

    /**
     * 删除已结束的连接，释放连接名额。
     *
     * @param socket 已结束的连接
     */
    private synchronized void release(Socket socket) {
        sockets.remove(socket);
        disconnect(socket);
    }

    /**
     * 关闭给定连接，不因单个连接失败而中止清理。
     *
     * @param socket 待关闭的套接字
     */
    private static void disconnect(Socket socket) {
        try {
            socket.close();
        } catch (IOException ex) {
            System.err.println("Socket close failed: " + ex.getMessage());
        }
    }

    /** 关闭监听端口和所有客户端，并停止后台任务。 */
    @Override
    public synchronized void close() {
        try {
            listener.close();
        } catch (IOException ex) {
            System.err.println("Listener close failed: " + ex.getMessage());
        }
        sockets.forEach(GameServer::disconnect);
        online.clear();
        workers.shutdownNow();
    }

    /** 一个已登录的本地连接及独立的游戏会话。 */
    private final class Peer {
        /** 在线名称。 */
        private final String name;
        /** 本机连接。 */
        private final Socket socket;
        /** 个人游戏状态。 */
        private final GameEngine engine;
        /** 只保存尚未发送的有限数量快照。 */
        private final BlockingQueue<GameSnapshot> frames = new ArrayBlockingQueue<>(64);

        /**
         * 绑定连接与已恢复的会话。
         *
         * @param name 玩家名称
         * @param socket 玩家连接
         * @param engine 独立游戏会话
         */
        Peer(String name, Socket socket, GameEngine engine) {
            this.name = name;
            this.socket = socket;
            this.engine = engine;
        }

        /**
         * 查询当前位置。
         *
         * @return 本人的房间
         */
        Room room() {
            return engine.state().room();
        }

        /**
         * 在更新在线表的同步区内复制位置，避免网络延迟改变历史快照。
         *
         * @param message 给本人的提示
         * @param finished 是否结束会话
         */
        void send(String message, boolean finished) {
            Map<String, String> locations = new HashMap<>();
            online.forEach((user, peer) -> locations.put(user, peer.room().id()));
            GameSnapshot snapshot = new GameSnapshot(name, room().id(), room().title(),
                    List.copyOf(room().directions()), locations, message, finished,
                    engine.state().player().journey().visited());
            if (!frames.offer(snapshot)) {
                disconnect(socket);
            }
        }
    }
}
