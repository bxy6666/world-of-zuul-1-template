/**
 * 校园文字探险。控制台 {@link cn.edu.whut.sept.zuul.Game} 只处理输入输出。
 * {@link cn.edu.whut.sept.zuul.GameEngine} 管理单局状态并分派命令。
 * 解析和分派共用 {@link cn.edu.whut.sept.zuul.CommandRegistry} 中的命令定义。
 * 每次有效变更产生一份新的玩家快照，引擎在自动保存成功后切换到这份快照。
 * <p>{@link cn.edu.whut.sept.zuul.Main} 在资源初始化前校验启动方式。
 * 本机服务为每位玩家保留独立的会话，只向同伴公开位置。</p>
 *
 * <p>桌面操作最终都以相同的命令进入会话。地图根据
 * {@link cn.edu.whut.sept.zuul.GameSnapshot#exits()} 寻找直达方向，
 * 罗盘、背包和文字输入共用提交入口。引擎完成校验和持久化后，
 * {@link cn.edu.whut.sept.zuul.CampusWindow#display(cn.edu.whut.sept.zuul.GameSnapshot)}
 * 才根据新快照刷新两个视图。切换画面、关闭动效和展开记录不产生移动。</p>
 */
package cn.edu.whut.sept.zuul;
