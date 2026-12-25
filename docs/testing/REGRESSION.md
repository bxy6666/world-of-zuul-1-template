# v0.1.0 · 迁移后的行为回归

> 以下命令使用 [迁移提交 32d6070 的源码](https://github.com/bxy6666/world-of-zuul-1-template/tree/32d6070f1ebd4f1ec27829a870ece793473b8b17)和当时的 JAR 名称。运行当前版本请参考[游戏指南](CANDIDATE.md)。

## 运行方法

安装 JDK 17，将 JAVA_HOME 指向 JDK 根目录。首次构建需要网络下载 Maven 3.9.12 和依赖。Windows 使用下列命令，Linux 和 macOS 使用 `./mvnw` 替换 `.\mvnw.cmd`。

```powershell
.\mvnw.cmd -B -ntp clean verify
java -jar target/zuul-0.1.0.jar
```

交互启动后输入 `help`、`go south` 和 `quit`。要完整复验原版输入，可用 `Get-Content docs/testing/original-input.txt | java -jar target/zuul-0.1.0.jar` 对比[原始输出](original-output.txt)。输出按行对比并忽略行末空白，出口顺序不属于 API 约定。

## 首次实测

2026 年 12 月 14 日，Windows 中文目录，JDK 25.0.2 编译目标为 Java 17。六个原始文件的 Git 内容标识在迁移前后一致。Temurin 17 实际运行新 JAR，八条输入的响应与原版一致。

| 测试类 | 用例 | 观察结果 |
| --- | ---: | --- |
| CommandTest | 10 | 合法命令、未知词和缺参可区分 |
| RoomTest | 3 | 出口单向、同方向替换和空出口行为符合预期 |
| ConsoleTest | 5 | 原版两词解析、帮助、五房间往返、无效输入和退出行为符合预期 |

共 18 项，失败、错误、跳过均为 0。构建耗时 9.041 秒。该耗时只代表一次本地执行。查看[日志摘录](V03-surefire.txt)或重新构建后打开 `target/surefire-reports` 下的 XML 文件。

![图 V03-01　Surefire 测试结果摘录](../screenshots/V03-01-tests.png)

图中选取实际 Maven 输出中的测试类、用例汇总、构建结果和时间行，排除了本机路径与下载日志。
