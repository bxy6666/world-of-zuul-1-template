package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * 校园探险桌面窗口。地图和操作区只呈现服务端确认的状态，不在本地推断移动结果。
 * 窗口的构造、消息更新及关闭回调均使用 Swing 事件派发线程。
 */
public final class CampusWindow extends JFrame {
    /** Swing 组件的序列化版本。 */
    private static final long serialVersionUID = 1L;
    /** 操作区的深色背景。 */
    static final Color PANEL = new Color(0x101c2d);
    /** 主要文字颜色。 */
    static final Color TEXT = new Color(0xe7eff8);
    /** 次级文字颜色。 */
    static final Color SUBTLE = new Color(0x9cb3c9);
    /** 玩家标识与提交按钮的强调色。 */
    static final Color AMBER = new Color(0xffcf80);
    /** 可交互控件的背景。 */
    static final Color CONTROL = new Color(0x243b54);
    /** 非阻塞命令发送回调。 */
    private final transient Consumer<String> send;
    /** 断开连接及释放外部资源的回调。 */
    private final transient Runnable onClose;
    /** 校园地图及位置标记。 */
    private final CampusPanel map = new CampusPanel();
    /** 连接状态与玩家名称。 */
    private final JLabel identity = label("正在连接…", 13, SUBTLE);
    /** 当前场景标题。 */
    private final JLabel location = label("校园迷踪", 23, TEXT);
    /** 滚动显示最近的操作和服务端反馈。 */
    private final JTextArea history = new JTextArea();
    /** 用户输入的命令。 */
    private final JTextField input = new JTextField();
    /** 命令对应的操作按钮，用于按状态统一启用或禁用。 */
    private final LinkedHashMap<String, JButton> buttons = new LinkedHashMap<>();
    /** 场景快捷操作共用文本命令的提交入口。 */
    private final SceneActions scene = new SceneActions(this::submit);
    /** 当前可见的物品窗口。 */
    private transient InventoryDialog inventory;
    /** 当前可见的存档管理窗口。 */
    private transient SaveDialog saves;
    /** 最近收到的完整游戏画面。 */
    private transient GameSnapshot current;
    /** 区分本机单人会话与连接演示。 */
    private final boolean solo;
    /** 结束后忽略迟到的网络消息。 */
    private boolean ended;

    /**
     * 创建桌面客户端，连接由调用方持有，窗口可见性由启动器控制。
     *
     * @param name 玩家显示名称
     * @param endpoint 当前连接地址，单人模式传入 null
     * @param send 将用户命令交给后台连接的非阻塞回调
     * @param onClose 窗口释放后调用一次的清理操作
     */
    public CampusWindow(String name, String endpoint, Consumer<String> send, Runnable onClose) {
        super("校园迷踪  ·  " + name + "  —  World of Zuul");
        this.solo = endpoint == null;
        this.send = send;
        this.onClose = onClose;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            /**
             * 窗口释放后停止接收画面更新，并通知启动器清理当前会话。
             *
             * @param event 游戏窗口已关闭的通知
             */
            @Override
            public void windowClosed(WindowEvent event) {
                ended = true;
                CampusWindow.this.onClose.run();
            }
        });
        map.walk(this::submit);
        add(map, BorderLayout.CENTER);
        add(controls(solo ? "进度自动保存到本机" : endpoint), BorderLayout.EAST);
        setActive(false);
        setMinimumSize(new Dimension(750, 620));
        setSize(1020, 686);
        setLocationByPlatform(true);
    }

    /**
     * 生成操作区，保留反馈面板的伸缩空间，窄窗口仍可使用全部命令。
     *
     * @param endpoint 连接地址
     * @return 侧边操作面板
     */
    private JPanel controls(String endpoint) {
        JPanel side = new JPanel(new BorderLayout(0, 12));
        side.setBackground(PANEL);
        side.setPreferredSize(new Dimension(348, 0));
        side.setBorder(new EmptyBorder(16, 16, 16, 16));
        JPanel top = transparent(new BorderLayout(0, 9));
        JPanel header = transparent(new BorderLayout(0, 5));
        header.add(identity, BorderLayout.NORTH);
        location.setFont(location.getFont().deriveFont(Font.BOLD));
        JPanel place = transparent(new BorderLayout(4, 0));
        place.add(location, BorderLayout.CENTER);
        JPanel menu = transparent(new GridLayout(1, 2, 4, 0));
        menu.add(action("帮助", "help"));
        menu.add(action("退出", "quit"));
        place.add(menu, BorderLayout.EAST);
        header.add(place, BorderLayout.CENTER);
        JLabel server = label(endpoint, 12, SUBTLE);
        server.setToolTipText(endpoint);
        header.add(server, BorderLayout.SOUTH);
        top.add(header, BorderLayout.NORTH);
        JPanel direction = transparent(new GridLayout(3, 3, 4, 4));
        direction.setPreferredSize(new Dimension(0, 108));
        direction.add(new JLabel());
        direction.add(action("北 ↑", "go north"));
        direction.add(new JLabel());
        direction.add(action("← 西", "go west"));
        JLabel center = label("移动", 13, SUBTLE);
        center.setHorizontalAlignment(JLabel.CENTER);
        direction.add(center);
        direction.add(action("东 →", "go east"));
        direction.add(new JLabel());
        direction.add(action("南 ↓", "go south"));
        direction.add(new JLabel());
        top.add(direction, BorderLayout.CENTER);
        JPanel utility = transparent(new GridLayout(3, 3, 5, 4));
        utility.add(action("观察 look", "look"));
        utility.add(action("返回 back", "back"));
        utility.add(action("背包", "items"));
        utility.add(action("任务", "quest"));
        utility.add(action("对话", "talk"));
        utility.add(action("提示", "hint"));
        utility.add(action("路线", "map"));
        utility.add(action("存档", "save"));
        utility.add(action("成绩", "stats"));
        top.add(utility, BorderLayout.SOUTH);
        JPanel actions = transparent(new BorderLayout(0, 8));
        actions.add(top, BorderLayout.NORTH);
        actions.add(scene, BorderLayout.SOUTH);
        side.add(actions, BorderLayout.NORTH);

        JPanel log = transparent(new BorderLayout(0, 6));
        JLabel caption = label("探索记录", 13, AMBER);
        caption.setLabelFor(history);
        log.add(caption, BorderLayout.NORTH);
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        history.setBackground(PANEL);
        history.setForeground(TEXT);
        history.setFont(font(14));
        JScrollPane scroll = new JScrollPane(history);
        scroll.setBorder(null);
        log.add(scroll, BorderLayout.CENTER);
        side.add(log, BorderLayout.CENTER);

        JPanel command = transparent(new BorderLayout(5, 6));
        input.setToolTipText("输入命令，按回车发送");
        input.getAccessibleContext().setAccessibleName("游戏命令");
        input.setFont(font(14));
        input.setBackground(new Color(0x091322));
        input.setCaretColor(AMBER);
        input.setForeground(TEXT);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CONTROL), new EmptyBorder(7, 8, 7, 8)));
        input.addActionListener(event -> submitInput());
        command.add(input, BorderLayout.CENTER);
        command.add(action("发送", ""), BorderLayout.EAST);
        side.add(command, BorderLayout.SOUTH);
        return side;
    }

    /**
     * 优先使用微软雅黑，未安装该字体的系统由 Java 回退到对话框字体。
     *
     * @param size 字号
     * @return 指定字号的字体
     */
    static Font font(int size) {
        return new Font("Microsoft YaHei", Font.PLAIN, size);
    }

    /**
     * 创建次级布局容器。
     *
     * @param layout 布局管理器
     * @return 继承背景的透明容器
     */
    static JPanel transparent(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    /**
     * 构建界面文本。
     *
     * @param text 标签内容
     * @param size 字号
     * @param color 文字颜色
     * @return 样式化标签
     */
    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setForeground(color);
        label.setFont(font(size));
        return label;
    }

    /**
     * 绑定按钮及命令。空命令专用于发送输入框内容。
     *
     * @param title 按钮文本
     * @param command 命令或空字符串
     * @return 已注册的按钮
     */
    private JButton action(String title, String command) {
        JButton button = new JButton(title);
        button.setFont(font(14));
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBorder(new EmptyBorder(7, 6, 7, 6));
        button.setForeground(command.isEmpty() ? PANEL : TEXT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText(command.isEmpty() ? "发送当前命令" : command);
        button.getModel().addChangeListener(event -> {
            Color base = command.isEmpty() ? AMBER : CONTROL;
            if (!button.isEnabled()) {
                button.setBackground(PANEL);
            } else if (button.getModel().isRollover() || button.hasFocus()) {
                button.setBackground(base.brighter());
            } else {
                button.setBackground(base);
            }
        });
        button.addActionListener(event -> {
            if (command.isEmpty()) {
                submitInput();
            } else if ("save".equals(command)) {
                saves = new SaveDialog(this, current, this::submit);
                saves.setVisible(true);
                saves = null;
            } else if ("map".equals(command)) {
                RouteDialog.open(this, current.history(), steps -> submit("back " + steps));
            } else if ("items".equals(command)) {
                inventory = new InventoryDialog(this, this::submit);
                inventory.refresh(current);
                inventory.setVisible(true);
                inventory = null;
            } else {
                submit(command);
            }
        });
        buttons.put(command, button);
        return button;
    }

    /** 读取一行命令，空白输入不产生网络请求。 */
    private void submitInput() {
        String command = input.getText().strip();
        if (!command.isEmpty() && input.isEnabled()) {
            input.setText("");
            submit(command);
        }
    }

    /**
     * 发送命令并保留玩家的操作记录。
     *
     * @param command 经整理的非空命令
     */
    private void submit(String command) {
        if (!ended) {
            if (dropsAll(command) && !confirmDropAll()) {
                return;
            }
            int target = saveTarget(command);
            if (target > 0) {
                if (!current.saves().usable(target)) {
                    append(current.saves().error());
                    return;
                }
                SaveView.Slot slot = current.saves().slots().get(target - 1);
                if (slot.occupied() && !SaveDialog.overwrite(saves == null ? this : saves, slot)) {
                    return;
                }
            }
            append("› " + command);
            send.accept(command);
            input.requestFocusInWindow();
        }
    }

    /**
     * 仅在引擎将清空背包时询问。命令词区分大小写，物品名和保留字 all 不区分大小写。
     *
     * @param line 输入框或物品按钮提交的命令
     * @return 是否将一次放下所有物品
     */
    static boolean dropsAll(String line) {
        String[] words = Parser.words(line);
        return words.length == 2 && "drop".equals(words[0]) && "all".equalsIgnoreCase(words[1]);
    }

    /**
     * 将对话框放在实际操作窗口上。默认选中取消，关闭对话框也不发送命令。
     *
     * @return 仅显式点击确认时为真
     */
    private boolean confirmDropAll() {
        String[] choices = {"确认放下", "取消"};
        return JOptionPane.showOptionDialog(inventory == null ? this : inventory,
                "将背包里的全部物品放在这里？", "确认放下", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, choices, choices[1]) == 0;
    }

    /**
     * 找到桌面输入将覆盖的手动档位。非法参数交回命令处理器提示用法。
     *
     * @param line 输入命令
     * @return 目标编号，无写入操作时为零
     */
    static int saveTarget(String line) {
        String[] words = Parser.words(line);
        if (!words[0].equals("save")) {
            return 0;
        }
        if (words.length == 1) {
            return 1;
        }
        return words.length == 2 && words[1].matches("[123]") ? Integer.parseInt(words[1]) : 0;
    }

    /**
     * 追加记录并限制日志长度，避免长时间联机积累无界文本。
     *
     * @param message 单条事件文本
     */
    private void append(String message) {
        if (message != null && !message.isBlank()) {
            history.append(message.strip() + "\n");
            int length = history.getDocument().getLength();
            if (length > 24000) {
                history.replaceRange("", 0, length - 16000);
            }
            history.setCaretPosition(history.getDocument().getLength());
        }
    }

    /**
     * 控制连接状态下的输入权限。
     *
     * @param active 是否接受输入
     */
    private void setActive(boolean active) {
        scene.setEnabled(active);
        map.setEnabled(active);
        input.setEnabled(active);
        buttons.values().forEach(button -> button.setEnabled(active));
    }

    /**
     * 更新地图、当前位置、出口和反馈区。仅允许通过有效出口移动。
     *
     * @param view 最新游戏快照
     */
    public void display(GameSnapshot view) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> display(view));
            return;
        }
        if (ended) {
            return;
        }
        current = view;
        if (view.saves() != null && view.saves().available()) {
            history.setFont(font(view.saves().fontSize()));
            input.setFont(history.getFont());
        }
        if (saves != null) {
            if (view.finished()) {
                saves.dispose();
            } else {
                saves.refresh(view.saves(), view.message());
            }
        }
        if (inventory != null) {
            if (view.finished()) {
                inventory.dispose();
            } else {
                inventory.refresh(view);
            }
        }
        map.display(view);
        map.route(view.history(), steps -> submit("back " + steps));
        location.setText(view.roomTitle());
        boolean portal = "pub".equals(view.roomId()) && view.directions().contains("north");
        JButton north = buttons.get("go north");
        north.setText(portal ? "传送 ↑" : "北 ↑");
        north.getAccessibleContext().setAccessibleDescription(
                portal ? "从酒吧向北进入传送室，随机抵达其他地点" : "向北移动");
        identity.setText(view.player() + "  ·  " + (view.finished() ? "已退出" : solo ? "单人游戏" : "在线"));
        identity.setForeground(view.finished() ? SUBTLE : AMBER);
        append(view.message());
        ended = view.finished();
        setActive(!ended);
        scene.refresh(view);
        buttons.forEach((key, button) -> {
            if (key.startsWith("go ")) {
                button.setEnabled(!ended && view.directions().contains(key.substring(3)));
            }
        });
    }

    /**
     * 保留最后一帧地图与反馈，停止接收命令并解释断开原因。
     *
     * @param reason 连接结束原因
     */
    public void disconnected(String reason) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> disconnected(reason));
            return;
        }
        if (!ended) {
            ended = true;
            if (inventory != null) {
                inventory.dispose();
            }
            if (saves != null) {
                saves.dispose();
            }
            identity.setText("连接已断开");
            identity.setForeground(AMBER);
            setActive(false);
            append(reason);
        }
    }
}
