package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * 校园探险桌面窗口。单人和本机双窗口演示共用同一套键鼠与命令入口。
 *
 * <p>按钮上的英文代表对应操作。带参数的按钮在选择物品或档位后确定参数。
 * {@link #submit(String)} 在用户确认后回显命令，结果由 {@link #display(GameSnapshot)}
 * 更新。读取长记录、切换近景等纯界面操作不会向游戏引擎发送命令。</p>
 *
 * <p>窗口构造、消息更新及关闭回调均在 Swing 事件派发线程执行。
 * 网络与数据库工作由调用方的后台线程完成。</p>
 */
public final class CampusWindow extends JFrame {
    /** Swing 组件的序列化版本。 */
    private static final long serialVersionUID = 1L;
    /** 操作区的深色背景。 */
    static final Color PANEL = NightControls.INK;
    /** 主要文字颜色。 */
    static final Color TEXT = NightControls.TEXT;
    /** 次级文字颜色。 */
    static final Color SUBTLE = NightControls.MUTED;
    /** 玩家标识与提交按钮的强调色。 */
    static final Color AMBER = NightControls.GOLD;
    /** 可交互控件的背景。 */
    static final Color CONTROL = NightControls.SLATE;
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
    /** 切换近景与地图时保留当前操作区。 */
    private final CampusStage stage;
    /** 顶部常驻当前目标，避免移动反馈刷掉线索。 */
    private final JLabel objective = label("", 15, AMBER);
    /** 动效开关只影响当前窗口。 */
    private boolean motion = true;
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
        getContentPane().setBackground(PANEL);
        add(header(endpoint), BorderLayout.NORTH);
        stage = new CampusStage(map, new CompassPad(this::action), journal());
        add(stage, BorderLayout.CENTER);
        add(toolbar(), BorderLayout.SOUTH);
        bindKeys();
        setActive(false);
        setMinimumSize(new Dimension(750, 620));
        Dimension desktop = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().getSize();
        setSize(Math.min(1190, desktop.width), Math.min(828, desktop.height));
        setLocationByPlatform(true);
    }

    /**
     * 地名与任务放在同一行，次要信息集中在右上角。
     *
     * @param endpoint 服务地址，单人模式为空
     * @return 顶部状态栏
     */
    private JPanel header(String endpoint) {
        JPanel row = transparent(new BorderLayout(16, 0));
        row.setBorder(new EmptyBorder(7, 16, 7, 13));
        location.setFont(font(22).deriveFont(Font.BOLD));
        row.add(location, BorderLayout.WEST);
        row.add(objective, BorderLayout.CENTER);
        JPanel tools = transparent(new BorderLayout(9, 0));
        identity.setToolTipText(endpoint);
        identity.setPreferredSize(new Dimension(70, 41));
        identity.setHorizontalAlignment(JLabel.RIGHT);
        tools.add(identity, BorderLayout.WEST);
        JPanel switches = transparent(new GridLayout(1, 3, 5, 0));
        JButton animate = NightControls.button("动效开", false, null);
        animate.setFont(font(14));
        animate.setToolTipText("切换场景和地图动效");
        animate.addActionListener(event -> toggleMotion(animate));
        switches.add(animate);
        switches.add(action("帮助", "help"));
        switches.add(action("退出", "quit"));
        tools.add(switches, BorderLayout.EAST);
        row.add(tools, BorderLayout.EAST);
        return row;
    }

    /**
     * 关闭环境动画时仍会显示最近确认的房间和物品。
     *
     * @param toggle 开关按钮
     */
    private void toggleMotion(JButton toggle) {
        motion = !motion;
        stage.motion(motion);
        toggle.setText(motion ? "动效开" : "动效关");
    }

    /**
     * 把九种常用操作和场景主操作放在底边，窗口变窄时图标和短标签仍保持完整。
     *
     * @return 固定高度的底部操作栏
     */
    private JPanel toolbar() {
        JPanel row = transparent(new BorderLayout(11, 0));
        row.setBorder(new EmptyBorder(10, 12, 11, 12));
        JPanel tools = transparent(new GridLayout(1, 9, 5, 0));
        for (String[] item : new String[][] {{"观察", "look"}, {"返回", "back"}, {"背包", "items"},
                {"任务", "quest"}, {"对话", "talk"}, {"提示", "hint"}, {"路线", "map"},
                {"存档", "save"}, {"成绩", "stats"}}) {
            JButton tool = action(item[0], item[1]);
            tool.setIcon(new ActionIcon(item[1]));
            tool.setBorder(new EmptyBorder(4, 2, 4, 2));
            tools.add(tool);
        }
        row.add(tools, BorderLayout.CENTER);
        scene.setPreferredSize(new Dimension(154, 65));
        row.add(scene, BorderLayout.EAST);
        return row;
    }

    /**
     * 记录区吸收垂直方向的剩余空间，底部命令行始终可见。
     * 记录和输入共用玩家的字号设置，长文本可交给 {@link #showHistory()} 显示。
     *
     * @return 操作反馈与命令输入
     */
    private JPanel journal() {
        JPanel side = transparent(new BorderLayout(0, 6));
        JPanel log = transparent(new BorderLayout(0, 4));
        JLabel caption = label("探索记录", 13, AMBER);
        caption.setLabelFor(history);
        JPanel heading = transparent(new BorderLayout());
        heading.add(caption);
        JButton expand = NightControls.button("展开记录", false, this::showHistory);
        expand.setFont(font(12));
        expand.setBorder(new EmptyBorder(2, 7, 2, 7));
        expand.setToolTipText("展开记录  ·  F3");
        heading.add(expand, BorderLayout.EAST);
        log.add(heading, BorderLayout.NORTH);
        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        history.setBackground(PANEL);
        history.setForeground(TEXT);
        history.setFont(font(14));
        JScrollPane scroll = NightControls.scroll(history);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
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
        input.registerKeyboardAction(event -> map.requestFocusInWindow(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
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
        JButton button = NightControls.button(title, command.isEmpty(), null);
        button.setFont(font(14));
        button.setName(command);
        if (!command.isEmpty()) {
            NightControls.command(button, command);
        }
        button.setToolTipText(command.isEmpty() ? "发送当前命令" : command);
        button.addActionListener(event -> {
            if (command.isEmpty()) {
                submitInput();
            } else if ("save".equals(command)) {
                saves = new SaveDialog(this, current, this::submit);
                saves.setVisible(true);
                saves = null;
            } else if ("map".equals(command)) {
                submit("map");
                RouteDialog.open(this, current.history(), steps -> submit("back " + steps));
            } else if ("items".equals(command)) {
                inventory = new InventoryDialog(this, this::submit);
                inventory.refresh(current);
                submit("items");
                inventory.setVisible(true);
                inventory = null;
            } else {
                submit(command);
            }
        });
        buttons.put(command, button);
        return button;
    }

    /** 地图操作不会抢走正在编辑的命令，Esc 可从命令行返回游戏。 */
    private void bindKeys() {
        map.setFocusable(true);
        for (String[] binding : new String[][] {{"UP", "go north"}, {"DOWN", "go south"},
                {"LEFT", "go west"}, {"RIGHT", "go east"}, {"W", "go north"}, {"A", "go west"},
                {"S", "go south"}, {"D", "go east"}, {"B", "items"}, {"Q", "quest"},
                {"H", "hint"}, {"R", "map"}, {"BACK_SPACE", "back"}, {"F5", "save"}}) {
            JButton button = buttons.get(binding[1]);
            bind(binding[0], () -> button.doClick(0));
            if (!binding[1].startsWith("go ")) {
                button.setToolTipText(button.getText() + "  ·  " + binding[0]);
            }
        }
        bind("M", stage::swap);
        bind("E", scene::activate);
        bind("F2", () -> input.requestFocusInWindow());
        bind("F3", this::showHistory);
    }

    /**
     * 文本编辑期间保留字母、光标和删除键的原有用途。
     *
     * @param stroke 键名
     * @param action 非输入状态的操作
     */
    private void bind(String stroke, Runnable action) {
        getRootPane().registerKeyboardAction(event -> {
            if (!ended && current != null && !input.isFocusOwner()) {
                action.run();
            }
        }, KeyStroke.getKeyStroke(stroke), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * 去掉重复的自动保存成功提示，保留手动存取和所有异常反馈。
     *
     * @param message 原始命令反馈
     * @return 探索记录中的文字
     */
    static String feedback(String message) {
        return message.endsWith(" · 已保存") ? message.substring(0, message.length() - " · 已保存".length()) : message;
    }

    /** 长清单可在独立窗口中选择和复制，阅读时新消息不会改变当前滚动位置。 */
    private void showHistory() {
        JDialog dialog = new JDialog(this, "探索记录", true);
        dialog.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));
        panel.setBackground(PANEL);
        JTextArea transcript = new JTextArea(history.getText());
        transcript.setEditable(false);
        transcript.setLineWrap(true);
        transcript.setWrapStyleWord(true);
        transcript.setFont(history.getFont());
        transcript.setForeground(TEXT);
        transcript.setBackground(PANEL);
        transcript.setCaretPosition(transcript.getDocument().getLength());
        panel.add(NightControls.scroll(transcript));
        panel.add(NightControls.button("返回游戏", false, dialog::dispose), BorderLayout.SOUTH);
        dialog.setContentPane(panel);
        dialog.setSize(Math.min(getWidth() - 70, 724), Math.min(getHeight() - 70, 596));
        dialog.setLocationRelativeTo(this);
        NightControls.dismissible(dialog);
        dialog.setVisible(true);
    }

    /** 读取一行命令，空白输入不产生网络请求。 */
    private void submitInput() {
        String command = input.getText().strip();
        if (!command.isEmpty() && input.isEnabled()) {
            input.setText("");
            submit(command);
            input.requestFocusInWindow();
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
        return SceneDialogs.confirm(inventory == null ? this : inventory, "确认放下",
                "将背包里的全部物品放在这里？", current.roomTitle() + "   ·   drop all", "确认放下");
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
            history.append((history.getDocument().getLength() == 0 ? "" : "\n") + message.strip());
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
        stage.display(view);
        map.route(view.history(), steps -> submit("back " + steps));
        location.setText(view.roomTitle());
        String target = new Story(view.flags(), 0).objective();
        objective.setText(view.finished() ? "" : target);
        objective.setToolTipText(target);
        identity.setText(view.finished() ? "已退出" : view.player());
        identity.setToolTipText(view.player() + (solo ? " · 单人游戏" : " · 在线"));
        append(feedback(view.message()));
        ended = view.finished();
        setActive(!ended);
        scene.refresh(view);
        buttons.get("back").setEnabled(!ended && !view.history().isEmpty());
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
