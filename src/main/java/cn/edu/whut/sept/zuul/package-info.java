/**
 * 校园文字探险。控制台 {@link cn.edu.whut.sept.zuul.Game} 只处理输入输出。
 * {@link cn.edu.whut.sept.zuul.GameEngine} 管理单局状态并分派命令。
 * 每条命令给出下一位置、反馈文字与会话结束标志。
 * 本机服务器负责按玩家保存位置并发送视图，Swing 客户端负责渲染及输入。
 */
package cn.edu.whut.sept.zuul;
