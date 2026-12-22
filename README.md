# 数据结构与算法 · Java 机考练习

在 Windows 桌面端选题，用 VS Code 补全 Java 方法，运行后回到练习窗口查看逐项得分。所有作答、测试和评分都在本地完成。

**[下载 Windows 轻量版](https://github.com/Infinite-06/java-dsa-practice/releases/latest/download/java-dsa-practice-windows.zip)**　·　[查看版本记录](https://github.com/Infinite-06/java-dsa-practice/releases)　·　[详细使用说明](assets/guide.txt)

![Java 机考练习主窗口，当前题为冒泡排序](docs/practice.png)

## 第一次使用

1. 安装完整的 **JDK 17 或更高版本**，设置 `JAVA_HOME` 或把 JDK 的 `bin` 目录加入 `PATH`。在 VS Code 中安装 Extension Pack for Java。
2. 下载上面的 Windows 压缩包，完整解压到可写目录，双击 **Java机考练习.exe**。请让 `app` 和 `projects` 保持在程序旁边。
3. 从 P01 开始。点击「在 VS Code 打开」，只在 `Test.java` 的 Begin 和 End 之间补全代码。部分题只需写方法体，其余题需写完整的方法声明和实现。
4. 保存文件，在 `Test.main` 上方点击 **Run**。看到终端显示 `Result file` 后，回到练习窗口，点击「读取结果并评分」。
5. 查看通过的测试点和结构特征。需要时再打开「参考答案与解析」。选择题支持按章节练习、随机抽题和错题复习。

每个编程题都是一个独立项目。例如 P01 的结果在 `projects/P01/output.dat`，同目录的 `output.check` 用于检测过期的结果。也可以在该题目录的终端运行以下命令。

```powershell
javac -encoding UTF-8 Test.java
java -cp . Test
```

## 模拟考试

点击左下角的「模拟考试」开始。每场随机抽取 **10 道单选题 × 2 分** 和 **8 道编程题 × 10 分**，卷内不重复，满分 **100 分**。

![模拟考试答题窗口](docs/exam.png)

- 左上角显示已用时间。暂时离开后继续计时，再次进入可续考。没有倒计时，手动交卷后停止计时。
- 单选题点击即保存，交卷前可以改选。编程题请从考试窗口打开 VS Code，保存并运行每题。每场使用独立的空白项目，结果文件在 `exams/考试目录/projects/题号/output.dat`。
- 「已运行」表示有匹配的结果文件。缺失、过期或无法评分的结果按 0 分计。交卷时汇总未舍入的分数，保留两位小数。成绩总览可查看分项得分和解析。下次点击「模拟考试」可查历史成绩。

## 恢复初始状态

**请先关闭相关 VS Code 窗口，并将要保留的文件复制到软件目录外。** 点击左下角「恢复初始状态」，输入「清空」并确认，将清除进度、作答、测试结果、备份和全部考试记录，重建 56 个空白项目。`projects`、`backups`、`exams` 内的所有文件都会删除，此操作无法撤销。只想重做一道编程题时，用「重练本题」即可。

## 题库

共 **56 道编程题、434 个测试点和 88 道单选题**。编程练习从模拟题逐步扩展到完整算法实现。

| 题号 | 练习内容 |
| --- | --- |
| P01–P03 | 冒泡排序、带哨兵的循环链表查找、递归求最小值 |
| P04–P13 | 比较排序、堆、数据流筛选、计数与基数排序 |
| P14–P23 | 递归、字符串、汉诺塔、数组与二分查找 |
| P24–P29 | 栈、循环队列、双向链表与哨兵操作 |
| P30–P36 | 二叉树重建、遍历和二叉搜索树 |
| P37–P43 | BFS、DFS、拓扑排序、最小生成树与最短路径 |
| P44–P50 | 网格动态规划、最大子数组、钢条切割 |
| P51–P56 | DFS 标记时机、树删除、双栈队列、爬楼梯、硬币与桶排序 |

单选题还覆盖渐近复杂度、主定理、算法正确性、循环不变式、数据结构操作和算法执行过程。

## 如何评分

每道编程题共 10 分。通常结果占 4 分，代码相似度占 6 分。P02 分别占 3 分和 7 分。

- 结果分按通过的测试点比例计算。
- 相似度分取指定方法体的 Java 抽象语法树特征，按数组读写、成员访问、方法调用、条件和返回表达式等特征的覆盖率计分。相同特征按出现次数匹配。
- 两项分别线性折算，使用未舍入值求和。相似度无法判断两段代码是否语义等价，有限的测试点也不能证明完整正确性。

**本项目用于自主练习。模拟评分不代表真实考试的算法、分数或判定标准。**

## 从源码构建

在 Windows 上准备 JDK 17+、PowerShell 和系统自带的 .NET Framework C# 编译器。JDK 的 `java`、`javac`、`jar` 需在 PATH 中可用。在仓库根目录执行下列命令。

```powershell
.\build.ps1 -Verify
```

脚本会在独立目录编译并运行参考答案，检查所有测试输出与评分，核对单选题结构，验证组卷、计时、续考、评分与重置流程，再生成带图标的 Windows 启动程序及空白项目。终端最后一行给出 ZIP 路径。仅构建时可省略 `-Verify`。

| 路径 | 用途 |
| --- | --- |
| [src/Practice.java](src/Practice.java) | Swing 桌面界面、练习进度、编辑器联动 |
| [src/ExamPanel.java](src/ExamPanel.java) 和 [src/ExamSession.java](src/ExamSession.java) | 考试窗口、抽题、计时、交卷和历史成绩 |
| [src/PracticeFiles.java](src/PracticeFiles.java) | 项目初始化、存档与恢复 |
| [src/Engine.java](src/Engine.java) | 结果校验与结构相似度评分 |
| [assets](assets) | 题目、代码模板、测试输入、标准结果和独立参考答案 |
| [tools/Verify.java](tools/Verify.java) | 参考解编译、运行与评分回归检查 |
| [tools/Launcher.cs](tools/Launcher.cs) | 查找本机 JDK 并启动桌面程序 |

请在解压后的练习目录作答。仓库里的 `assets` 是出题模板，直接编辑会改变后续构建出的题库。
