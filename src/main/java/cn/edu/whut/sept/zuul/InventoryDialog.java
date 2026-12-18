package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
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
    private InventoryView items;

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
        move.setBackground(CampusWindow.AMBER);
        move.setForeground(CampusWindow.PANEL);
        footer.add(actions);
        panel.add(footer, BorderLayout.SOUTH);
        setContentPane(panel);
        ground.addListSelectionListener(event -> select(ground, bag));
        bag.addListSelectionListener(event -> select(bag, ground));
        move.addActionListener(event -> transfer());
        use.addActionListener(event -> send.accept(action(bag.getSelectedValue())));
        clear.addActionListener(event -> send.accept("drop all"));
        recover.addActionListener(event -> recover());
        close.addActionListener(event -> dispose());
        setMinimumSize(new Dimension(700, 420));
        setSize(760, 476);
        setLocationRelativeTo(owner);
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
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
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
            JLabel row = caption(item.description() + "     " + item.grams() + " g", 15);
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
        JButton button = new JButton(text);
        button.setFont(CampusWindow.font(15));
        button.setBackground(CampusWindow.CONTROL);
        button.setForeground(CampusWindow.TEXT);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBorder(new EmptyBorder(9, 6, 9, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * 以一帧数据重建两列。重新绑定数据会清除选择，故同时禁用依赖旧选择的按钮。
     *
     * @param frame 服务器或本地确认的状态
     */
    void refresh(GameSnapshot frame) {
        items = frame.inventory();
        title.setText(frame.roomTitle() + "     ·     背包  " + Inventory.weight(items.carried())
                + " / " + items.capacity() + " g");
        ground.setListData(items.ground().toArray(Item[]::new));
        bag.setListData(items.carried().toArray(Item[]::new));
        selection.setText("选择物品查看详情");
        preview.setText((items.ground().isEmpty() ? "地面没有物品" : "地面合计 " + Inventory.weight(items.ground())
                + " g") + "    ·    " + (items.carried().isEmpty() ? "背包为空" : "已携带 " + items.carried().size() + " 件"));
        feedback.setText(frame.message().lines().findFirst().orElse(""));
        feedback.setToolTipText(frame.message());
        move.setEnabled(false);
        use.setEnabled(false);
        clear.setEnabled(!items.carried().isEmpty());
        recover.setEnabled(!items.misplaced().isEmpty());
    }

    /**
     * 选中一列后清除另一列的高亮。
     *
     * @param active 本次选中的列表
     * @param other 另一列
     */
    private void select(JList<Item> active, JList<Item> other) {
        Item item = active.getSelectedValue();
        if (item == null) {
            return;
        }
        // 清除另一列也会发出选择事件。上面的空值检查保护当前选择，避免相互清空。
        other.clearSelection();
        boolean carried = active == bag;
        selection.setText(item.details());
        preview.setText(items.describe(item, carried));
        move.setText(carried ? "放下" : "拾取");
        move.setEnabled(true);
        use.setText("cookie".equals(item.name()) ? "食用" : "使用");
        use.setEnabled(carried && !action(item).isEmpty());
    }

    /**
     * 选中物品对应的使用命令。
     *
     * @param item 玩家选中的物品
     * @return 可执行命令，空串表示没有直接操作
     */
    private static String action(Item item) {
        return switch (item.name()) {
            case "cookie" -> "eat cookie";
            case "keycard", "toolkit", "notebook" -> "use " + item.name();
            case "fuse" -> "repair";
            default -> "";
        };
    }

    /** 根据选择列决定转移方向。引擎可能因超重拒绝请求，收到确认后才刷新两列。 */
    private void transfer() {
        Item item = ground.getSelectedValue();
        send.accept(item != null ? "take " + item.name() : "drop " + bag.getSelectedValue().name());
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
