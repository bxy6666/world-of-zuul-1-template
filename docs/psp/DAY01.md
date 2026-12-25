# 12 月 14 日 · 从原始程序到可重复验证的构建

以下四项更新归入 [v0.1.0](../../CHANGELOG.md#版本演进)，表中沿用开发时的编号。

## 验收与规模

| 更新原编号 | 评审或实测 | 源码变化 | 追踪 |
| --- | --- | --- | --- |
| V01 | 原始交互输入八条指令，验证有效和无效路径，进程正常退出 | 0 | [Issue 1](https://github.com/bxy6666/world-of-zuul-1-template/issues/1) · [PR 2](https://github.com/bxy6666/world-of-zuul-1-template/pull/2) |
| V02 | 核对六个类、五个房间、八条出口和 28 个检查点，目检两张图 | 0 | [Issue 3](https://github.com/bxy6666/world-of-zuul-1-template/issues/3) · [PR 4](https://github.com/bxy6666/world-of-zuul-1-template/pull/4) |
| V03 | Wrapper 构建，18 项测试通过，Java 17 执行 JAR 的输出与原版逐行一致 | 原始六类只移动，新增 195 行测试 | [Issue 5](https://github.com/bxy6666/world-of-zuul-1-template/issues/5) · [PR 6](https://github.com/bxy6666/world-of-zuul-1-template/pull/6) |
| V04 | 生成含私有成员的 Javadoc，再次执行全部测试，对照原始输出 | 生产源码增加 210 行、删除 184 行，含注释与排版 | [Issue 7](https://github.com/bxy6666/world-of-zuul-1-template/issues/7) · [CI 验证](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/49241551080) |

统计使用 `git diff -M --numstat`，仅含 src 目录，不统计文档、生成文件和二进制图片。V03 之前模板没有自动化构建，前两版由本地复验，V04 开始运行 Java CI。首次测试用时 9.041 秒，不计作个人净工时。本人投入见[时间记录](README.md)，暂缺的数字不用于计算偏差和生产率。

## 缺陷与环境问题

| 发现阶段 | 现象、原因与影响 | 处理及复验 |
| --- | --- | --- |
| V01 环境 | JAVA_HOME 指向不存在的编译器目录 | 用可用的 JDK 编译，项目脚本只在本次进程选择 JDK。系统默认 Java 17 可运行打包产物。 |
| V02 文档评审 | 模板 Game 头部注释放在 package 前。quit 的旧说明称会再次确认，与实现不符 | V04 修正声明位置和退出说明，用生成的类页及带参退出用例复核。 |
| V02 输入边界 | 原版 Parser 遇到输入流末尾时直接调用 nextLine，脚本不含 quit 时可能抛出异常 | 保留原版行为并标注文档。V06 将处理输入流结束并补充用例。 |
| V04 持续集成 | 首次构建成功，但上传报告的组件触发运行环境弃用警告 | [第一次运行](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/49240714475)后更新组件，[复验](https://github.com/bxy6666/world-of-zuul-1-template/actions/runs/49241551080)成功，检查注解数为 0。 |

## 下次验证的重点

新增一个只用于测试的命令，验证一次注册即可识别、列入帮助并执行。命令词未知或参数缺失时位置应保持不变。保留原版移动和退出的用例，用来区分有意的解析规则变化与意外回归。
