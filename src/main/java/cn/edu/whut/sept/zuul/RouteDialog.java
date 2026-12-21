package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/**
 * 预览最近到最早的访问记录。调用方在 Swing 事件派发线程传入服务端确认的路径。
 * 选择列表项只更改摘要，只有明确确认后才请求引擎执行一次原路回退。
 */
final class RouteDialog {
    /** 仅供静态调用。 */
    private RouteDialog() {
    }

    /**
     * 打开完整的原路返回列表。
     *
     * @param owner 所属游戏窗口
     * @param history 按时间排列的历史地点标识
     * @param onBack 提交正整数步数的回调
     */
    static void open(Window owner, List<String> history, IntConsumer onBack) {
        open(owner, history, 1, onBack);
    }

    /**
     * 从地图入口预选目标，允许改选同一地点更早的记录。
     *
     * @param owner 所属窗口
     * @param history 从远到近排列的历史地点标识
     * @param selected 初选返回步数
     * @param onBack 选定步数的回调
     */
    static void open(Window owner, List<String> history, int selected, IntConsumer onBack) {
        JDialog dialog = new JDialog(owner, "返回路线", Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        Color background = NightControls.INK;
        Color surface = NightControls.SLATE;
        Color text = NightControls.TEXT;
        Color amber = NightControls.GOLD;
        Font font = new Font("Microsoft YaHei", Font.PLAIN, 15);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));
        content.setBackground(background);
        JLabel route = new JLabel("没有可返回的房间。");
        route.setForeground(text);
        route.setFont(font.deriveFont(Font.BOLD));
        content.add(route, BorderLayout.NORTH);

        String[] rows = new String[history.size()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = "    back " + (i + 1) + "       " + stop(history, i + 1);
        }
        JList<String> stops = new JList<>(rows);
        stops.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stops.getAccessibleContext().setAccessibleName("返回目的地");
        stops.setFont(font);
        stops.setFixedCellWidth(380);
        stops.setFixedCellHeight(38);
        stops.setVisibleRowCount(Math.min(7, rows.length));
        stops.setForeground(text);
        stops.setBackground(surface);
        stops.setSelectionBackground(new Color(0x33506d));
        stops.setSelectionForeground(amber);

        JPanel controls = new JPanel(new BorderLayout(18, 0));
        controls.setOpaque(false);
        JButton cancel = NightControls.button(rows.length > 0 ? "取消" : "关闭", false, dialog::dispose);
        controls.add(cancel, BorderLayout.WEST);
        if (rows.length > 0) {
            JScrollPane scroll = NightControls.scroll(stops);
            content.add(scroll, BorderLayout.CENTER);
            JButton confirm = NightControls.button("", true, null);
            confirm.setPreferredSize(new java.awt.Dimension(160, 44));
            controls.add(confirm, BorderLayout.EAST);
            // 行号从零开始，命令步数从一开始。取消选择时不能发出 back 0。
            stops.addListSelectionListener(event -> {
                int count = stops.getSelectedIndex() + 1;
                confirm.setEnabled(count > 0);
                if (count > 0) {
                    route.setText(summary(history, count));
                    confirm.setText("返回 " + count + " 步");
                    NightControls.command(confirm, "back " + count);
                }
            });
            stops.setSelectedIndex(selected - 1);
            confirm.addActionListener(event -> {
                dialog.dispose();
                onBack.accept(stops.getSelectedIndex() + 1);
            });
            dialog.getRootPane().setDefaultButton(confirm);
        }
        content.add(controls, BorderLayout.SOUTH);
        NightControls.dismissible(dialog);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setMinimumSize(dialog.getSize());
        dialog.setLocationRelativeTo(owner);
        if (rows.length > 0) {
            stops.ensureIndexIsVisible(selected - 1);
        }
        dialog.setVisible(true);
    }

    /**
     * 复用同一份路线摘要，长路径保留第一站与终点。
     *
     * @param history 按时间顺序排列的历史标识
     * @param steps 正整数步数，不能超过历史长度
     * @return 到达地点的简短摘要
     */
    static String summary(List<String> history, int steps) {
        String first = stop(history, 1);
        return switch (steps) {
            case 1 -> first;
            case 2 -> first + "  →  " + stop(history, 2);
            case 3 -> first + "  →  " + stop(history, 2) + "  →  " + stop(history, 3);
            default -> first + "  →  …  →  " + stop(history, steps);
        };
    }

    /**
     * 在原始返回栈上按步数定位。
     *
     * @param history 历史地点标识
     * @param steps 待返回步数
     * @return 相应的中文地名
     */
    private static String stop(List<String> history, int steps) {
        return CampusPanel.siteTitle(history.get(history.size() - steps));
    }
}
