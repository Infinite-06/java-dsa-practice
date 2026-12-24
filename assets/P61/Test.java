import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P61    用 TreeMap 建图
--------------------------------------------------------------
Define Vertex and build a weighted directed graph using TreeMap.
static class Vertex implements Comparable<Vertex>
Map<Vertex, Map<Vertex, Integer>> buildGraph(Vertex[] V, Edge[] edges)

1. 在 Exam 内定义静态嵌套类 Vertex。提供 String name 字段和构造方法
   Vertex(String x)。实现 public int compareTo(Vertex o)，按名称字典序
   升序比较，同名返回 0。实现 public String toString()，返回顶点名称。
2. 编写 buildGraph，返回两层 TreeMap 构成的带权有向图 G。
   V 包含全部顶点，名称为互异的大写字母，顺序任意。
   框架提供 Edge 类。边 e 从 e.u 指向 e.v，权值 e.w 为 0 到 99。
   边的端点和 V 中的同名顶点可能是不同对象。
   外层顶点和内层邻点均按名称升序排列。每个顶点有独立的邻接表，
   无出边时保留空表。允许自环。同向重边取最小权值，反向边单独处理。

输入首项是顶点名序列。AC7 表示从 A 到 C 的边，权值为 7。
示例输入  DBAC AC7 AB3 AC2 BA6
示例输出  {A={B=3, C=2}, B={A=6}, C={}, D={}}
在 Begin 和 End 之间补全整个 Vertex 类和 buildGraph 方法。无需打印。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO

    /********** End **********/

    static class Edge {
        final Vertex u, v;
        final int w;

        Edge(Vertex u, Vertex v, int w) {
            this.u = u;
            this.v = v;
            this.w = w;
        }
    }
}

public class Test extends Exam {
    static String test(String line) throws Exception {
        String[] t = line.split(" ");
        Vertex[] V = new Vertex[t[0].length()];
        for (int i = 0; i < V.length; i++)
            V[i] = new Vertex(t[0].substring(i, i + 1));

        // Check key comparison even if the builder supplies its own comparator.
        for (int i = 0; i < V.length; i++) {
            Comparable<Vertex> key = V[i];
            String name = t[0].substring(i, i + 1);
            if (!name.equals(V[i].name) || !name.equals(V[i].toString()))
                return "顶点名称错误";
            for (int j = 0; j < V.length; j++) {
                String other = t[0].substring(j, j + 1);
                if (Integer.signum(key.compareTo(new Vertex(other))) != Integer.signum(name.compareTo(other)))
                    return "顶点比较错误";
            }
        }

        Edge[] edges = new Edge[t.length - 1];
        for (int i = 1; i < t.length; i++)
            edges[i - 1] = new Edge(new Vertex(t[i].substring(0, 1)),
                    new Vertex(t[i].substring(1, 2)), Integer.parseInt(t[i].substring(2)));

        Map<Vertex, Map<Vertex, Integer>> G = new Exam().buildGraph(V, edges);
        if (!(G instanceof TreeMap)) return "外层必须使用 TreeMap";
        Set<Map<Vertex, Integer>> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Map<Vertex, Integer> adj : G.values()) {
            if (!(adj instanceof TreeMap)) return "内层必须使用 TreeMap";
            if (!seen.add(adj)) return "不同顶点不能共用同一张邻接表";
        }
        return G.toString();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P61");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P61 "))
            throw new IOException("Open the P61 folder and run Test.main in that folder.");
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
