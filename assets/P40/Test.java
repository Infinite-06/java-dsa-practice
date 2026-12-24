import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;

/*------------------------------------------------------------
【Programming Design】    Practice P40    DFS 拓扑排序
--------------------------------------------------------------
Implement both methods for DFS-based topological sorting of a DAG.
void Dfs(Map<Vertex, ArrayList<Vertex>> G, Vertex u, LinkedList<Vertex> ls)
void topologicalSort(Map<Vertex, ArrayList<Vertex>> G)

输入为顶点数、占位符 - 和有向边。AB 表示 A 指向 B，图保证无环。
Dfs 按邻接表顺序递归访问白色邻点，完成时将当前顶点插入 ls 表头。
topologicalSort 先重置所有顶点的颜色、时间和前驱，再按 A、B… 的顺序
从每个白色顶点启动 Dfs。最后用 System.out.println(ls) 输出一次结果。
测试时顶点可能已被访问。请在作答区补全两个方法，包含方法声明。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Vertex implements Comparable<Vertex> {
    String key;
    int d, f;
    Color col;
    Vertex pi;

    Vertex(String k) {
        key = k;
        d = Integer.MAX_VALUE;
        f = Integer.MAX_VALUE;
        col = Color.WHITE;
        pi = null;
    }

    @Override
    public String toString() {
        return key;
    }

    public int compareTo(Vertex o) {
        return key.compareTo(o.key);
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.split(" ");
        Map<Vertex, ArrayList<Vertex>> G = new TreeMap<>();
        Vertex[] v = new Vertex[Integer.parseInt(t[0])];
        for (int i = 0; i < v.length; i++) {
            v[i] = new Vertex("" + (char)('A' + i));
            G.put(v[i], new ArrayList<>());
        }
        for (int i = 2; i < t.length; i++)
            G.get(v[t[i].charAt(0)-'A']).add(v[t[i].charAt(1)-'A']);
        // Simulate a previous traversal on larger graphs.
        if (v.length > 5)
            for (Vertex x : v) x.col = Color.BLACK;
        e.topologicalSort(G);
        return null;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P40");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P40 "))
            throw new IOException("Open the P40 folder and run Test.main in that folder.");
        Files.deleteIfExists(check);
        String stamp = digest(src) + " " + digest(input);
        ArrayList<String> outputs = new ArrayList<>();
        String example = null;
        for (String line : Files.readAllLines(input)) {
            String result;
            PrintStream console = System.out, errors = System.err;
            ByteArrayOutputStream log = new ByteArrayOutputStream();
            try (PrintStream quiet = new PrintStream(log, true, java.nio.charset.StandardCharsets.UTF_8)) {
                System.setOut(quiet);
                System.setErr(quiet);
                result = test(line);
                if (result == null)
                    result = log.toString(java.nio.charset.StandardCharsets.UTF_8).strip()
                            .replaceAll("\\s*\\R\\s*", " / ");
            } catch (Exception | AssertionError | StackOverflowError err) {
                result = "ERROR " + err;
            } finally {
                System.setOut(console);
                System.setErr(errors);
            }
            result = result.replace("\n", "\\n").replace("\r", "\\r");
            outputs.add(result);
            if (example == null) example = line + "  ->  " + result;
        }
        if (!stamp.equals(digest(src) + " " + digest(input)))
            throw new IOException("Files changed. Please run again.");
        Files.write(out, outputs);
        Files.writeString(check, stamp + " " + digest(out));
        if (example != null) System.out.println(example);
    }

    static String digest(Path path) throws Exception {
        byte[] data = Files.readAllBytes(path);
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(data));
    }
}
