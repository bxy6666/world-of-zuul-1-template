package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

/** 展示当前玩家独立的自动档、手动档和显示偏好。 */
final class SaveDialog extends JDialog {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 命令由桌面窗口统一提交。 */
    private final transient Consumer<String> submit;
    /** 自动档居首，手动档按编号排列。 */
    private final JPanel rows = CampusWindow.transparent(new GridLayout(4, 1, 0, 7));
    /** 设置区和返回按钮。 */
    private final JPanel controls = CampusWindow.transparent(new BorderLayout(16, 0));
    /** 本次读写反馈。 */
    private final JLabel status = CampusWindow.label("", 14, CampusWindow.SUBTLE);

    /**
     * 打开当前玩家的进度列表。
     *
     * @param owner 所属地图
     * @param current 初始画面
     * @param submit 提交存取或字号设置
     */
    SaveDialog(Window owner, GameSnapshot current, Consumer<String> submit) {
        super(owner, "存档与设置", ModalityType.DOCUMENT_MODAL);
        this.submit = submit;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 15));
        root.setBackground(CampusWindow.PANEL);
        root.setBorder(new EmptyBorder(22, 25, 22, 25));
        root.add(CampusWindow.label(current.player() + "   ·   存档与设置", 20, CampusWindow.TEXT), BorderLayout.NORTH);
        root.add(rows, BorderLayout.CENTER);
        JPanel footer = CampusWindow.transparent(new BorderLayout(0, 13));
        footer.add(status, BorderLayout.NORTH);
        footer.add(controls);
        controls.add(CampusWindow.label("记录与输入字号", 15, CampusWindow.TEXT), BorderLayout.WEST);
        JButton close = InventoryDialog.button("返回地图");
        close.addActionListener(event -> dispose());
        controls.add(close, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
        root.registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setContentPane(root);
        refresh(current.saves(), "读取手动档会更新自动进度，其他槽位保持不变。");
        setMinimumSize(new Dimension(740, 510));
        setSize(786, 548);
        setLocationRelativeTo(owner);
    }

    /**
     * 根据已确认的快照刷新可读、可写状态。
     *
     * @param view 当前玩家的进度摘要
     * @param message 最新命令反馈
     */
    void refresh(SaveView view, String message) {
        boolean ready = view.available();
        rows.removeAll();
        rows.add(row(view.auto(), ready));
        view.slots().forEach(slot -> rows.add(row(slot, view.usable(slot.number()))));
        JPanel fonts = CampusWindow.transparent(new GridLayout(1, 3, 7, 0));
        for (int size : List.of(14, 16, 18)) {
            JButton option = choice(String.valueOf(size), "font", size);
            if (size == view.fontSize()) {
                option.setBackground(CampusWindow.AMBER);
                option.setForeground(CampusWindow.PANEL);
            }
            option.setEnabled(ready);
            fonts.add(option);
        }
        BorderLayout layout = (BorderLayout) controls.getLayout();
        if (layout.getLayoutComponent(BorderLayout.CENTER) != null) {
            controls.remove(layout.getLayoutComponent(BorderLayout.CENTER));
        }
        controls.add(fonts, BorderLayout.CENTER);
        status.setText(view.error().isEmpty() ? message.lines().findFirst().orElse("") : view.error());
        status.setForeground(view.error().isEmpty() ? CampusWindow.SUBTLE : CampusWindow.AMBER);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    /**
     * 一行显示场景、保存时间和该档对应的任务。
     *
     * @param slot 存档摘要
     * @param readable 能否安全操作
     * @return 自动或手动存档行
     */
    private JPanel row(SaveView.Slot slot, boolean readable) {
        int number = slot.number();
        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setBackground(new Color(0x192d44));
        row.setBorder(new EmptyBorder(9, 16, 9, 14));
        row.add(CampusWindow.label(number == 0 ? "自动" : "手动 " + number, 16, CampusWindow.AMBER),
                BorderLayout.WEST);
        JPanel summary = CampusWindow.transparent(new GridLayout(2, 1));
        String title = slot.occupied() ? slot.room() + "     " + slot.time() : "尚未保存";
        summary.add(CampusWindow.label(readable ? title : "无法读取", 16, CampusWindow.TEXT));
        summary.add(CampusWindow.label(slot.task(), 14, CampusWindow.SUBTLE));
        row.add(summary);
        if (number != 0) {
            JPanel options = CampusWindow.transparent(new GridLayout(1, 2, 7, 0));
            options.setPreferredSize(new Dimension(166, 40));
            JButton save = choice(slot.occupied() ? "覆盖" : "保存", "save", number);
            JButton load = choice("读取", "load", number);
            save.setEnabled(readable);
            load.setEnabled(readable && slot.occupied());
            options.add(save);
            options.add(load);
            row.add(options, BorderLayout.EAST);
        }
        return row;
    }

    /**
     * 绑定可由命令行复现的操作。
     *
     * @param text 按钮文字
     * @param verb 注册的命令
     * @param number 槽位号或字号
     * @return 带唯一名称的按钮
     */
    private JButton choice(String text, String verb, int number) {
        JButton button = InventoryDialog.button(text);
        button.setName(verb + number);
        button.getAccessibleContext().setAccessibleName(text + " " + number);
        button.addActionListener(event -> submit.accept(verb + " " + number));
        return button;
    }

    /**
     * 针对已有进度明确提示将被替换的地点，并默认选中取消。
     *
     * @param owner 当前操作窗口
     * @param slot 将被替换的进度
     * @return 玩家是否明确同意
     */
    static boolean overwrite(Window owner, SaveView.Slot slot) {
        String[] actions = {"确认覆盖", "取消"};
        return JOptionPane.showOptionDialog(owner, "替换手动档 " + slot.number() + " 中的进度？\n"
                + slot.room() + "   ·   " + slot.task() + "\n" + slot.time(), "覆盖存档",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, actions, actions[1]) == 0;
    }
}
