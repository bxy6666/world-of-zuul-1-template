package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** 物品操作只发送命令，列表以引擎回传的实际结果为准。 */
final class InventoryDialog extends JDialog {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 当前地点与背包负重。 */
    private final JLabel title = caption("", 20);
    /** 两份清单的共用详情。 */
    private final JLabel selection = caption("", 16);
    /** 选中项的重量与动作预览。 */
    private final JLabel preview = caption("", 14);
    /** 最近一次操作反馈。 */
    private final JLabel feedback = caption("", 14);
    /** 地面清单。 */
    private final JList<Item> ground = listBox("地面物品");
    /** 当前随身携带的物品。 */
    private final JList<Item> bag = listBox("随身背包");
    /** 选中物品的主要操作。 */
    private final JButton move = button("拾取");
    /** 执行剧情道具或食用命令。 */
    private final JButton use = button("使用");
    /** 放下所有物品。 */
    private final JButton clear = button("全部放下");
    /** 查询并找回误放物品。 */
    private final JButton recover = button("找回物品");
    /** 复用界面的一条命令入口。 */
    private final transient Consumer<String> send;
    /** 最近一次收到的物品视图。 */
    private transient InventoryView items;

    /**
     * 打开两份并列清单。
     *
     * @param owner 游戏窗口
     * @param send 向引擎提交命令
     */
    InventoryDialog(Window owner, Consumer<String> send) {
        super(owner, "随身物品", ModalityType.DOCUMENT_MODAL);
        this.send = send;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(CampusWindow.PANEL);
        panel.setBorder(new EmptyBorder(22, 26, 22, 26));
        panel.add(title, BorderLayout.NORTH);
        JPanel lists = CampusWindow.transparent(new GridLayout(1, 2, 16, 0));
        lists.add(column("当前场景", ground));
        lists.add(column("随身背包", bag));
        panel.add(lists, BorderLayout.CENTER);
        JPanel footer = CampusWindow.transparent(new GridLayout(0, 1, 0, 4));
        selection.setForeground(CampusWindow.AMBER);
        feedback.setForeground(CampusWindow.SUBTLE);
        for (JLabel label : List.of(selection, preview, feedback)) {
            footer.add(label);
        }
        JPanel actions = CampusWindow.transparent(new GridLayout(1, 5, 9, 0));
        JButton close = button("返回地图");
        for (JButton action : List.of(move, use, clear, recover, close)) {
            actions.add(action);
        }
        NightControls.emphasize(move, true);
        NightControls.command(clear, "drop all");
        NightControls.command(recover, "recover …");
        actions.setPreferredSize(new Dimension(0, 46));
        footer.add(actions);
        panel.add(footer, BorderLayout.SOUTH);
        setContentPane(panel);
        NightControls.dismissible(this);
        quickAction(ground, move);
        quickAction(bag, use);
        ground.addListSelectionListener(event -> select(ground, bag));
        bag.addListSelectionListener(event -> select(bag, ground));
        move.addActionListener(event -> sendIfSelected(
                transferCommand(ground.getSelectedValue(), bag.getSelectedValue())));
        use.addActionListener(event -> sendIfSelected(action(bag.getSelectedValue())));
        clear.addActionListener(event -> send.accept("drop all"));
        recover.addActionListener(event -> recover());
        close.addActionListener(event -> dispose());
        setMinimumSize(new Dimension(700, 420));
        setSize(760, 476);
        setLocationRelativeTo(owner);
    }

    /**
     * 地面列表双击或回车拾取，背包中只执行使用或食用。空白区域和无效选择不能提交命令。
     *
     * @param list 允许快捷操作的清单
     * @param action 复用已有的拾取或使用按钮
     */
    private static void quickAction(JList<Item> list, JButton action) {
        list.registerKeyboardAction(event -> {
            if (!list.isSelectionEmpty()) {
                action.doClick(0);
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), JComponent.WHEN_FOCUSED);
        list.addMouseListener(new MouseAdapter() {
            /**
             * 列表会把空白区域映射到最近一行，因此还要判断实际行边界。
             *
             * @param event 物品列表的鼠标事件
             */
            @Override
            public void mouseClicked(MouseEvent event) {
                int row = list.getSelectedIndex();
                if (row >= 0 && event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event)
                        && list.getCellBounds(row, row).contains(event.getPoint())) {
                    action.doClick(0);
                }
            }
        });
    }

    /**
     * 将清单与标题放在同一列。
     *
     * @param name 列名
     * @param list 物件
     * @return 有滚动条的清单
     */
    private static JPanel column(String name, JList<Item> list) {
        JPanel panel = CampusWindow.transparent(new BorderLayout(0, 8));
        panel.add(caption(name, 15), BorderLayout.NORTH);
        JScrollPane scroll = NightControls.scroll(list);
        panel.add(scroll);
        return panel;
    }

    /**
     * 构造统一的物品列表。
     *
     * @param name 无障碍名称
     * @return 仅允许单选的清单
     */
    private static JList<Item> listBox(String name) {
        JList<Item> list = new JList<>();
        list.setName(name);
        list.getAccessibleContext().setAccessibleName(name);
        list.setBackground(new Color(0x16283e));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((box, item, index, selected, focused) -> {
            JLabel row = caption(item.details(), 14);
            row.setToolTipText(item.details());
            row.setBorder(new EmptyBorder(9, 12, 9, 8));
            row.setOpaque(true);
            row.setBackground(selected ? CampusWindow.CONTROL.brighter() : box.getBackground());
            return row;
        });
        return list;
    }

    /**
     * 构建单行文本。
     *
     * @param text 文字
     * @param size 字号
     * @return 禁用 HTML 的标签
     */
    private static JLabel caption(String text, int size) {
        return CampusWindow.label(text, size, CampusWindow.TEXT);
    }

    /**
     * 操作按钮。
     *
     * @param text 操作文字
     * @return 统一样式的控件
     */
    static JButton button(String text) {
        JButton button = NightControls.button(text, false, null);
        button.setBorder(new EmptyBorder(9, 6, 9, 6));
        return button;
    }

    /**
     * 以一帧数据重建两列。重新绑定数据会清除选择，故同时禁用依赖旧选择的按钮。
     *
     * @param frame 服务器或本地确认的状态
     */
    void refresh(GameSnapshot frame) {
        String reply = CampusWindow.feedback(frame.message());
        feedback.setText(reply.startsWith("房间合计 ") ? "" : reply.lines().findFirst().orElse(""));
        feedback.setToolTipText(reply);
        InventoryView next = frame.inventory();
        title.setText(frame.roomTitle() + "     ·     地面  " + Inventory.weight(next.ground())
                + " g     ·     背包  " + Inventory.weight(next.carried()) + " / " + next.capacity() + " g");
        if (next.equals(items)) {
            return;
        }
        items = next;
        ground.setListData(items.ground().toArray(Item[]::new));
        bag.setListData(items.carried().toArray(Item[]::new));
        clearDetails();
        clear.setEnabled(!items.carried().isEmpty());
        recover.setEnabled(!items.misplaced().isEmpty());
    }

    /** 取消选择或收到新快照后，恢复两列总览，防止按钮继续指向上一次选中的物品。 */
    private void clearDetails() {
        selection.setText("选择物品查看详情");
        preview.setText("地面 " + items.ground().size() + " 件    ·    已携带 " + items.carried().size()
                + " 件    ·    剩余负重 " + (items.capacity() - Inventory.weight(items.carried())) + " g");
        move.setText("拾取");
        NightControls.command(move, "take …");
        use.setText("使用");
        NightControls.command(use, "use …");
        move.setEnabled(false);
        use.setEnabled(false);
    }

    /**
     * 选中一列后清除另一列的高亮。
     *
     * <p>切换列表和主动取消都会产生空选择事件。前者应保留另一列的详情，
     * 后者才将两个依赖物品的按钮一起禁用。</p>
     *
     * @param active 本次选中的列表
     * @param other 另一列
     */
    private void select(JList<Item> active, JList<Item> other) {
        Item item = active.getSelectedValue();
        if (item == null) {
            // 切换列表也会触发旧列的取消事件，只有两边都未选中时才恢复总览。
            if (other.isSelectionEmpty()) {
                clearDetails();
            }
            return;
        }
        other.clearSelection();
        boolean carried = active == bag;
        selection.setText(item.details());
        preview.setText(items.describe(item, carried));
        move.setText(carried ? "放下" : "拾取");
        NightControls.command(move, (carried ? "drop " : "take ") + item.name());
        NightControls.command(use, action(item).isEmpty() ? "use …" : action(item));
        move.setEnabled(true);
        use.setText("cookie".equals(item.name()) ? "食用" : "使用");
        use.setEnabled(carried && !action(item).isEmpty());
    }

    /**
     * 选中物品对应的使用命令。
     *
     * @param item 当前背包选项，取消选择时为空
     * @return 可执行命令，空串表示没有直接操作
     */
    static String action(Item item) {
        if (item == null) {
            return "";
        }
        return switch (item.name()) {
            case "cookie" -> "eat cookie";
            case "keycard", "toolkit", "notebook" -> "use " + item.name();
            case "fuse" -> "repair";
            default -> "";
        };
    }

    /**
     * 根据点击时的两列选择决定转移方向。只有恰好一列选中物品时才允许转移。
     *
     * @param groundItem 地面选项，未选择时为空
     * @param bagItem 背包选项，未选择时为空
     * @return 拾取或放下命令，选择无效时返回空串
     */
    static String transferCommand(Item groundItem, Item bagItem) {
        if (groundItem != null && bagItem == null) {
            return "take " + groundItem.name();
        }
        return groundItem == null && bagItem != null ? "drop " + bagItem.name() : "";
    }

    /**
     * 按钮事件到达前选择可能已经改变。没有可执行操作时，不提交空命令。
     *
     * @param command 按当前选择计算的命令
     */
    private void sendIfSelected(String command) {
        if (!command.isEmpty()) {
            send.accept(command);
        }
    }

    /** 仅列出可以从别处找回的任务物品。 */
    private void recover() {
        String[] names = items.misplaced().stream().map(Item::description).toArray(String[]::new);
        Object chosen = JOptionPane.showInputDialog(this, "找回到当前位置", "遗失物品",
                JOptionPane.PLAIN_MESSAGE, null, names, names[0]);
        if (chosen != null) {
            items.misplaced().stream().filter(item -> item.description().equals(chosen)).findFirst()
                    .ifPresent(item -> send.accept("recover " + item.name()));
        }
    }
}
