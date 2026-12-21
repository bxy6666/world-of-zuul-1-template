package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.NightControls.*;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** 选择从正门重新开始，或从上次停留的场景继续。 */
final class SoloMenu extends JFrame {
    /** Swing 序列化标识。 */
    private static final long serialVersionUID = 1L;
    /** 当前进度或启动失败时的提示。 */
    private final JLabel status = label("正在读取进度…", 15, MUTED);
    /** 新建游戏或重试检查存档。 */
    private final JButton start;
    /** 无自动进度时保持禁用。 */
    private final JButton resume;
    /** 是否需要先重新检查数据库。 */
    private boolean retry;
    /** 已存在的自动进度需要二次确认。 */
    private boolean saved;

    /**
     * 构建单人入口。
     *
     * @param name 本地玩家
     * @param inspect 重新查询存档
     * @param launch 新游戏传入 true，继续游戏传入 false
     */
    SoloMenu(String name, Runnable inspect, Consumer<Boolean> launch) {
        super("校园迷踪  ·  World of Zuul");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        NightCampus cover = new NightCampus();
        cover.setLayout(new GridBagLayout());
        setContentPane(cover);

        JPanel copy = new JPanel(new BorderLayout(0, 7));
        copy.setOpaque(false);
        JLabel chapter = label("停  电  之  夜     /     WORLD OF ZUUL", 14, GOLD);
        chapter.setFont(chapter.getFont().deriveFont(Font.BOLD));
        copy.add(chapter, BorderLayout.NORTH);
        JLabel title = label("校园迷踪", 66, TEXT);
        Font display = new Font("Noto Serif SC", Font.BOLD, 66);
        title.setFont(display.canDisplayUpTo("校园迷踪") == -1 ? display : title.getFont().deriveFont(Font.BOLD));
        copy.add(title, BorderLayout.CENTER);
        copy.add(label("找到停电的源头，重新点亮校园。", 16, TEXT), BorderLayout.SOUTH);

        start = button("新游戏", true, () -> {
            if (retry) {
                inspect.run();
            } else if (!saved || SceneDialogs.confirmReset(status)) {
                launch.accept(true);
            }
        });
        resume = button("继续游戏", false, () -> launch.accept(false));
        JPanel actions = new JPanel(new GridLayout(3, 1, 0, 10));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(38, 0, 23, 0));
        actions.setPreferredSize(new Dimension(272, 222));
        actions.add(start);
        actions.add(resume);
        actions.add(button("退出", false, this::dispose));

        JPanel menu = new JPanel(new BorderLayout());
        menu.setOpaque(false);
        menu.add(copy, BorderLayout.NORTH);
        menu.add(actions, BorderLayout.CENTER);
        JPanel player = new JPanel(new GridLayout(2, 1, 0, 4));
        player.setOpaque(false);
        JLabel identity = label("玩家  ·  " + name, 15, TEXT);
        identity.setToolTipText(identity.getText());
        player.add(identity);
        player.add(status);
        menu.add(player, BorderLayout.SOUTH);
        GridBagConstraints place = new GridBagConstraints();
        place.weightx = 1;
        place.anchor = GridBagConstraints.WEST;
        place.insets = new Insets(0, 68, 0, 0);
        menu.setPreferredSize(new Dimension(286, menu.getPreferredSize().height));
        cover.add(menu, place);

        setMinimumSize(new Dimension(680, 520));
        setSize(1060, 684);
        setLocationRelativeTo(null);
        busy("正在读取进度…");
    }

    /**
     * 开始异步读写后禁止重复启动。
     *
     * @param message 等待原因
     */
    void busy(String message) {
        status.setText(message);
        start.setEnabled(false);
        resume.setEnabled(false);
    }

    /**
     * 给出可选操作，优先让玩家回到上次停留的场景。
     *
     * @param room 自动存档对应的地点，无存档时为空串
     */
    void ready(String room) {
        retry = false;
        saved = !room.isEmpty();
        status.setText(saved ? "自动存档  ·  " + room : "暂无自动存档");
        start.setText("新游戏");
        start.setEnabled(true);
        resume.setEnabled(saved);
        emphasize(start, !saved);
        emphasize(resume, saved);
        // 让回车、焦点和高亮按钮指向同一操作，已有进度时优先续玩。
        JButton preferred = saved ? resume : start;
        getRootPane().setDefaultButton(preferred);
        preferred.requestFocusInWindow();
    }

    /**
     * 让用户修复路径或文件权限后重新检查。
     * 读取失败与不存在存档是两类结果，前者不能开放覆盖入口。
     */
    void failed() {
        retry = true;
        start.setText("重新读取");
        start.setEnabled(true);
        resume.setEnabled(false);
        status.setText("无法读取进度，请检查存档文件。");
        emphasize(start, true);
        emphasize(resume, false);
        getRootPane().setDefaultButton(start);
        start.requestFocusInWindow();
    }
}
