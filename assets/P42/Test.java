import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P42    Prim 最小生成树
--------------------------------------------------------------
Implement Prim on an undirected graph.
void Prim(Map<Vertex, Map<Vertex, Integer>> G, Vertex R)

第一项为顶点数，从 A 连续编号。AB4 表示边 AB 权重 4，权值为 0 到 99。无向连
通图，从 A 开始。设置 key 为连接边权、pi 为父结点。根 key=0，输出总权。
框架先从末顶点运行，再用同一张图从 A 运行。每次都要重置所有顶点的 key、pi。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Vertex implements Comparable<Vertex> {
    String name;
    int key;
    Vertex pi;

    Vertex(String x) {
        key = Integer.MAX_VALUE;
        name = x;
        pi = null;
    }

    public int compareTo(Vertex o) {
        return name.compareTo(o.name);
    }

    public String toString() {
        return name;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.split(" ");
        int n = Integer.parseInt(t[0]);
        Vertex[] v = new Vertex[n];
        for (int i = 0; i < n; i++) v[i] = new Vertex("" + (char)('A'+i));

        Map<Vertex, Map<Vertex, Integer>> G = new TreeMap<>();
        for (Vertex x : v) G.put(x, new TreeMap<>());
        for (int i = 1; i < t.length; i++) {
            Vertex a = v[t[i].charAt(0)-65], b = v[t[i].charAt(1)-65];
            int w = Integer.parseInt(t[i].substring(2));
            G.get(a).put(b,w);
            G.get(b).put(a,w);
        }
        e.Prim(G, v[n - 1]);
        e.Prim(G, v[0]);

        int sum = 0;
        if (v[0].key != 0 || v[0].pi != null) return "root error";
        for (int i = 1; i < n; i++) {
            Vertex x = v[i];
            if (!Objects.equals(G.get(x).get(x.pi), x.key)) return "edge error";
            sum += x.key;
            for (int j = 0; j < n && x != null && x != v[0]; j++) x = x.pi;
            if (x != v[0]) return "parent error";
        }
        return "" + sum;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P42");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P42 "))
            throw new IOException("Open the P42 folder and run Test.main in that folder.");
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
