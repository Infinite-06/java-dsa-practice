# ALG

Windows 上的离线 Java 数据结构与算法练习软件。内置编辑器、编译器、逐题评分和计时模拟考试。作答和成绩保存在本机。

**[下载 ALG 1.6.0 安装包（Windows x64）](https://github.com/Infinite-06/java-dsa-practice/releases/download/v1.6.0/ALG-Setup-1.6.0-x64.exe)**　·　[版本记录](https://github.com/Infinite-06/java-dsa-practice/releases)　·　[使用说明](assets/guide.txt)　·　[快捷键](assets/shortcuts.txt)

## 第一次使用

1. 运行安装包，从桌面或开始菜单打开 **ALG**。安装版自带 OpenJDK，无需另装 Java 或 VS Code。
2. 选题并点击「内置作答」。左边是题目、框架和测试用例，右边是 `Test.java` 中 Begin 和 End 之间的作答区。P10 迭代版只写方法体，其他题按题面补全整个方法。
3. 按 **F5** 保存并运行，成功后点「查看评分」。答完可单独打开「参考答案与解析」。代码以当前用户的权限执行，请只运行可信代码。
4. 如需使用 VS Code，可通过「在 VS Code 打开」编辑同一项目，保存后再回到 ALG 运行。也可以配置本地 JDK 和 Java 扩展后直接运行 `Test.main`。避免在两处同时修改同一项目。

[便携 ZIP](https://github.com/Infinite-06/java-dsa-practice/releases/latest/download/java-dsa-practice-windows.zip) 需要本机安装完整的 JDK 17 或更高版本，设置 `JAVA_HOME` 或把 JDK 的 `bin` 加入 `PATH`。完整解压到可写目录，双击 `ALG.exe`。

## 内置编辑器

![P11 作答示例，输入 node. 后显示 Node 的字段和可用方法](docs/editor.png)

编辑器用 Java 编译器分析本题框架、当前作答和 Java 类型。输入 `.` 可查看自定义类的字段、方法和继承成员，也支持数组、泛型和链式调用。输入 `fori`、`foreach`、`if`、`while` 或 `sout` 后按 Tab 展开代码片段。补全不会读取参考答案。

| 操作 | 快捷键 |
| --- | --- |
| 复制、剪切、粘贴 | Ctrl+C、Ctrl+X、Ctrl+V。未选中时复制或剪切整行 |
| 撤销、重做 | Ctrl+Z、Ctrl+Y 或 Ctrl+Shift+Z |
| 调出候选、查看签名 | Ctrl+Space 或 Alt+/、Ctrl+Shift+Space |
| 选取、接受、取消提示 | ↑ 或 ↓、Tab 或 Enter、Esc |
| 缩进、减少缩进、格式化整个作答区 | Tab、Shift+Tab、Shift+Alt+F |
| 行注释、移动行、复制行 | Ctrl+/、Alt+↑ 或 ↓、Shift+Alt+↑ 或 ↓ |
| 查找、替换、跳转行号 | Ctrl+F、Ctrl+H、Ctrl+G |
| 定位下一处错误、保存、保存并运行 | F8、Ctrl+S、F5 |

在「快捷键」页勾选 **Ctrl+S 保存时格式化整个作答区**，按 Ctrl+S、按 F5 或返回时选择保存，都会自动整理缩进、空格和换行。默认关闭，设置保存在本机的 `editor.properties` 中，练习和考试共用。格式化只作用于当前题的可编辑部分，可按 Ctrl+Z 撤销。含文本块、Unicode 转义或超过 60000 个字符的作答会原样保留。

分析范围为当前题目的 Java 文件。代码尚未写完整时，提示可能暂时缺失或出现错误标记。Ctrl+D 依次选中匹配项，编辑器不提供多光标、跨项目重构或断点调试。

答题窗口支持 Windows 标准最大化与还原。点击标题栏右上角的最大化按钮、双击标题栏或按 Win+↑ 即可放大窗口。

## 测试结果

按 F5 后，「示例输出」只展示一组普通示例。「完整控制台」保留程序通过 `System.out`、`System.err` 实际打印的内容和换行，长输出可以翻页。程序会运行所有测试，因此同一条打印语句可能多次执行。再次运行或关闭窗口会清除本次打印记录。评分会逐行核对全部测试结果。

每种编程解法都有独立项目。例如 P01 的结果在 `projects/P01/output.dat`，同目录的 `output.check` 用于检测过期的结果。也可以在该题目录的终端运行以下命令。

```powershell
javac -encoding UTF-8 Test.java
java -cp . Test
```

## 模拟考试

点击左下角的「模拟考试」开始。每场随机抽取 **10 道单选题 × 2 分** 和 **8 道编程题 × 10 分**，卷内不重复，满分 **100 分**。

- 左上角显示已用时间。暂时离开后继续计时，再次进入可续考。没有倒计时，手动交卷后停止计时。
- 单选题点击即保存，交卷前可以改选。编程题请从考试窗口进入「内置作答」或打开 VS Code，保存并运行每题。每场使用独立的空白项目，结果文件在 `exams/考试目录/projects/题号/output.dat`。
- 「已运行」表示有匹配的结果文件。缺失、过期或无法评分的结果按 0 分计。交卷时汇总未舍入的分数，保留两位小数。成绩总览可查看分项得分和解析。下次点击「模拟考试」可查历史成绩。

## 恢复本题和清空全部记录

**重新做一道题**时，选中题目，点击右下角「恢复本题」并核对题号。单选题清除本题选项和成绩。编程题请先保存并关闭对应的 VS Code 窗口，软件会将本题原项目移入 `backups`，重建空白项目并清除该题成绩。交卷前也可在模拟考试中单独恢复本题，考试继续计时，备份放在本场考试目录下。

**清空全部记录**会删除 `projects`、`backups`、`exams` 中的所有文件和练习进度，重建 58 个空白项目。操作不可撤销。请先将要保留的文件复制到软件目录外，再点击主窗口左下角「清空全部记录」，输入「清空」并确认。

## 题库

共 **50 道编程题、58 个独立项目、3,921 个测试点和 88 道单选题**。左侧只显示大类，编程题和单选题分别顺序编号。筛选后仍显示题库中的固定题号。选择「模拟测试」可以集中查看 P01、P10、P28。

| 分类 | 编程题 | 单选题 | 主要内容 |
| --- | --- | --- | --- |
| 复杂度与证明 | — | Q01–Q11 | 渐近记号、循环计数、反例与循环不变式 |
| 排序算法 | P01–P09 | Q12–Q27 | 比较排序、计数排序、基数排序 |
| 数据结构 | P10–P27 | Q28–Q51 | 链表、栈、队列、集合、堆、二叉树与 BST |
| 递归与基础算法 | P28–P38 | Q52–Q59 | 递推、主定理、汉诺塔、数组与查找 |
| 动态规划与分治 | P39–P44 | Q60–Q71 | 网格、最大子数组、钢条切割、硬币与爬楼梯 |
| 图论 | P45–P50 | Q72–Q88 | BFS、DFS、拓扑排序、最小生成树与最短路 |

P10 哨兵链表查找、P15 循环队列、P18 最大堆下沉、P27 判定 BST、P42 最大子数组、P43 钢条切割、P46 深度优先搜索均可在题内切换解法。每种解法有独立的分数和「恢复此解法」按钮。考试每题只抽一种解法。

## v1.6.0 中英文选择题

88 道单选题均可用右上角的「English」或「中文」切换题名、题干、四个选项和解析。练习、模拟考试和交卷复习共用语言偏好，重启后继续沿用。切换时保留当前选项、答题记录和计时。两种语言共用题号、选项顺序和答案，支持按中英文题名搜索。

## v1.5.9 循环队列与二叉搜索树

- P15 可在 −1 判空和预留空位两种实现之间切换。原项目与成绩保留，P15-B 独立作答。两种实现使用相同的 64 组输入。
- P24 后继与 P25 前驱分别要求补全 `Tree_Minimum` 和 `Tree_Maximum`。每题有 64 组相邻结点查询和 32 组独立的子树极值查询。

## v1.5.8 命名与接口修正

- P08 恢复 `void radixSort(int a[])` 和 `int[] countingSort(int a[], int idx)`，保留独立的 `int numberdigit(int a, int n)`。用整数除法确定位数，个位编号为 0，排序结果写回原数组。136 组测试分别检查完整排序、按位稳定排序和取位。
- P10-B 沿用原查找方法的 node、nil 和 x。P27-B 沿用 `boolean isBST(TreeNode x)`。

## v1.5.7 的其他更新

- P10 增加递归查找，P27 增加逐结点检查子树极值的普通递归判定。原解法仍使用原目录，新项目分别为 `P10-B`、`P27-B`。
- P19 使用固定大小的最大堆保留最小的 k 项。只需补全 `maintain`，当新值小于堆顶时替换堆顶并从根下沉一次。
- P22 插入重复键时向左走。P29–P34 参考答案改用 if 分支，保留原递归思路。
- P42-A 需要完整实现分治与跨中点查找。新增 36 组跨中点独立测试。
- P45、P46-A 在遍历方法内初始化。迭代 DFS 在首次出栈时标记，跳过已经访问的邻点。

## 从旧版升级

从 v1.5.8 升级时会新增 P15-B，并保留 P24、P25 作答区已有的代码。请补全相应的极值方法后重新运行。

首次启动会备份并更新可识别的旧框架，原 P18 的作答转入 P18-A。从 v1.5.7 升级时，P08 的旧代码和结果会备份到 `backups`，新模板从空白作答开始，清除 P08 的旧练习成绩。从 v1.5.5 升级时，P08 保留原方法，请补齐取位方法，P19 的旧实现会备份并重建。其余已保存的分数作为历史记录，需重新运行才能按新版评分。已交卷报告保持原样。自行改过题面或框架的用户请先备份，再用「恢复本题」获取新模板。

保存作答并关闭 ALG。已安装的用户重新运行安装包即可沿用安装目录。安装器只更新程序，保留 `projects`、`progress.properties`、`backups` 和 `exams`。首次安装的默认目录是 `%LOCALAPPDATA%\Programs\ALG`。系统卸载后个人数据仍留在原目录。

从早期便携版迁移时，先备份以上文件和目录。安装后在首次启动前将要迁移的个人数据复制到新目录，避免覆盖已有作答。首次从 1.3 之前的题库升级会备份旧项目，改版题恢复为空白题。

题库清单首列是保存成绩和读取资源用的固定标识，末列是界面和 VS Code 使用的新编号。比如旧 P02 对应新 P10，旧 P03 对应新 P28。

## 如何评分

每道编程题共 10 分。通常结果占 4 分，代码相似度占 6 分。P10 迭代版分别占 3 分和 7 分。

- 结果分按通过的测试点比例计算。
- 相似度分取指定方法体的 Java 抽象语法树特征，按数组读写、成员访问、方法调用、条件和返回表达式等特征的覆盖率计分。相同特征按出现次数匹配。
- **相似度严格大于 50% 时，相似度分给满。** 等于或低于 50% 时仍按原比例计分。普通题相似度为 50% 得 3 分，超过 50% 得 6 分。结果分单独计算。两项均按未舍入值计算，练习和考试规则相同。

**本项目用于自主练习。模拟评分不代表真实考试的算法、分数或判定标准。**

## 从源码构建

在 Windows 上准备 JDK 17+、PowerShell 和系统自带的 .NET Framework C# 编译器。JDK 的 `java`、`javac`、`jar` 需在 PATH 中可用。在仓库根目录执行下列命令。

```powershell
.\build.ps1 -Verify
```

脚本会在独立目录编译并运行参考答案，检查所有测试输出与评分，核对单选题结构，验证组卷、计时、续考、评分与重置流程，再生成带图标的 Windows 启动程序及空白项目。还会检查编辑器的 Java 类型分析、剪贴板和快捷键。终端最后一行给出 ZIP 路径。仅构建时可省略 `-Verify`。

构建安装包还需 `jpackage`、NSIS 3 和可再分发的 Windows x64 Java 运行环境，包含 `java.exe`、`javaw.exe`、`javac.exe`、编译器模块和许可文件。以下路径请替换为实际位置。随附版本及源码信息见 [OpenJDK.txt](assets/OpenJDK.txt)。

```powershell
.\build.ps1 -Verify -Installer -Runtime 'C:\Build\JustJ' -MakeNsis 'C:\Build\NSIS\Bin\makensis.exe'
```

两种构建均输出到独立的 `build` 子目录，不读取已安装软件中的个人进度。

如需复现编辑器压力测试，在仓库根目录执行以下命令。测试使用固定随机种子、独立剪贴板和内存画布，逐步核对撤销、重做后的文本及排版范围。连续 15 秒没有进展时，测试进程会打印界面线程栈并退出。

```powershell
New-Item -ItemType Directory -Force build/stress
javac --release 17 -encoding UTF-8 -d build/stress src/*.java tools/EditorStress.java
java '-Djava.awt.headless=true' -Xmx256m -cp 'build/stress;.' EditorStress 1080
```

| 路径 | 用途 |
| --- | --- |
| [src/Practice.java](src/Practice.java) | Swing 桌面界面、练习进度、编辑器联动 |
| [src/ExamPanel.java](src/ExamPanel.java) 和 [src/ExamSession.java](src/ExamSession.java) | 考试窗口、抽题、计时、交卷和历史成绩 |
| [src/PracticeFiles.java](src/PracticeFiles.java) | 项目初始化、存档与恢复 |
| [src/AnswerEditor.java](src/AnswerEditor.java) 和 [src/JavaPad.java](src/JavaPad.java) | 作答、编译运行与编辑操作 |
| [src/JavaAssist.java](src/JavaAssist.java)、[src/PadSearch.java](src/PadSearch.java)、[src/JavaFormat.java](src/JavaFormat.java) | 类型提示、编译诊断、查找替换与格式化 |
| [packaging/setup.nsi](packaging/setup.nsi) | 安装、快捷方式和卸载 |
| [src/Engine.java](src/Engine.java) | 结果校验与结构相似度评分 |
| [assets](assets) | 题目、代码模板、测试输入、标准结果和独立参考答案 |
| [src/RawConsole.java](src/RawConsole.java) | 内置编辑器的打印输出与分页 |
| [tools/ExpandCases.py](tools/ExpandCases.py) | 从公开版 v1.5.2 数据重新生成测试集，需完整 Git 历史和 Python 3.10 以上版本 |
| [tools/Verify.java](tools/Verify.java) | 参考解编译、运行与评分回归检查 |
| [tools/Launcher.cs](tools/Launcher.cs) | 查找本机 JDK 并启动桌面程序 |

请在软件生成的项目中作答。仓库里的 `assets` 是出题模板，直接编辑会改变后续构建出的题库。
