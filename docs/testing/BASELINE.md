# v0.1.0 · 原始游戏运行记录

2026 年 12 月 14 日，在 Windows 上使用 JDK 25.0.2 的 `javac --release 17` 编译模板提交 `9c68839` 的六个源文件，使用 Temurin 17.0.20.1 执行。运行过程未修改模板源码。

## 复现

以下 PowerShell 命令可在原始模板或[首次运行快照](https://github.com/bxy6666/world-of-zuul-1-template/tree/9180a0dd230d82a2d8806b11f2f8ed6cdfdffe8a)的仓库根目录运行，要求 JDK 17 或更新版本的编译器可用。打开交互模式后依次输入[脚本中的八行](original-input.txt)。

```powershell
$files = (Get-ChildItem src -Recurse -Filter '*.java').FullName
javac --release 17 -encoding UTF-8 -d out @files
java -cp out cn.edu.whut.sept.zuul.Main
```

首次运行快照中也可以直接执行 `Get-Content docs/testing/original-input.txt | java -cp out cn.edu.whut.sept.zuul.Main`。管道输入没有键盘回显，参见[标准输出](original-output.txt)。不同 JDK 打印出口的顺序可能不同。

## 实测结果

| 输入 | 观察 |
| --- | --- |
| `help` | 帮助列出 go、quit、help |
| `go north` | 输出 `There is no door!`，下一条仍从校门出发 |
| `go south`、`go east` | 进入实验室、管理办公室 |
| `go west`、`go north` | 经实验室回到校门 |
| `quit now`、`quit` | 首次提示 `Quit what?`，第二次输出告别语，进程返回 0 |

![原版控制台运行画面](../screenshots/V01-01-original-console.png)

图 V01-01 在单独的控制台显示窗口中运行原版 Java 进程。浅绿色是逐行送入的输入，浅色文字是进程输出，和直接运行所得标准输出逐字核对。
