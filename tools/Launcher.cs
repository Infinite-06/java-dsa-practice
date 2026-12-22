using System;
using System.Diagnostics;
using System.IO;
using System.Collections.Generic;
using System.Windows.Forms;
using System.Reflection;
using System.Text.RegularExpressions;

[assembly: AssemblyTitle("Java 机考练习")]
[assembly: AssemblyProduct("Java 机考练习")]
[assembly: AssemblyDescription("数据结构与算法 Java 机考练习系统")]
[assembly: AssemblyVersion("1.2.0.0")]

static class Launcher {
    static IEnumerable<string> JdkBins() {
        string home = Environment.GetEnvironmentVariable("JAVA_HOME");
        if (!String.IsNullOrWhiteSpace(home))
            yield return Path.Combine(home.Trim('"'), "bin");
        foreach (string part in (Environment.GetEnvironmentVariable("PATH") ?? "").Split(';')) {
            string dir = part.Trim().Trim('"');
            if (Regex.IsMatch(dir, @"^[A-Za-z]:[\\/]")) yield return dir;
        }
    }

    static string FindJava() {
        foreach (string bin in JdkBins()) {
            try {
                string exe = Path.Combine(bin, "javaw.exe");
                string compiler = Path.Combine(bin, "javac.exe");
                if (!File.Exists(exe) || !File.Exists(compiler)) continue;
                var start = new ProcessStartInfo(compiler, "-version") {
                    CreateNoWindow = true, UseShellExecute = false,
                    RedirectStandardOutput = true, RedirectStandardError = true
                };
                using (var p = Process.Start(start)) {
                    if (!p.WaitForExit(5000)) continue;
                    var m = Regex.Match(p.StandardOutput.ReadToEnd() + p.StandardError.ReadToEnd(), @"javac\s+(\d+)");
                    if (p.ExitCode == 0 && m.Success && int.Parse(m.Groups[1].Value) >= 17) return exe;
                }
            } catch (Exception) { continue; }
        }
        return null;
    }

    [STAThread]
    static int Main(string[] args) {
        bool check = args.Length == 1 && args[0] == "--check";
        try {
            string root = AppDomain.CurrentDomain.BaseDirectory;
            string jar = Path.Combine(root, @"app\Practice.jar");
            if (!File.Exists(jar) || !Directory.Exists(Path.Combine(root, "projects")))
                throw new Exception("请先完整解压下载包，确保 app、projects 和程序在同一目录。");
            string exe = FindJava();
            if (exe == null) throw new Exception("请安装完整的 JDK 17 或更新版本，并设置 JAVA_HOME 或将 JDK 的 bin 目录加入 PATH。");
            if (!check) Process.Start(new ProcessStartInfo(exe, "-jar \"" + jar + "\"") {
                WorkingDirectory = root, UseShellExecute = false
            });
            return 0;
        } catch (Exception ex) {
            if (!check) MessageBox.Show(ex.Message, "Java 机考练习", MessageBoxButtons.OK, MessageBoxIcon.Error);
            return 1;
        }
    }
}
