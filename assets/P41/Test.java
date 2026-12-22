import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;

/*------------------------------------------------------------
【Programming Design】    Practice P41    Kruskal 最小生成树
--------------------------------------------------------------
Build the MST using Kruskal and explicit component sets.
ArrayList<Edge> Kruskal(ArrayList<Edge> edges, Map<Vertexx, Set<Vertexx>> ust)

第一项为顶点数，从 A 连续编号。AB4 表示边 AB 权重 4，权值为 0 到 99。无向连
通简单图。已为每个顶点建单元素集合，返回树边列表。框架验证连通性，输出总权。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Vertexx implements Comparable<Vertexx> {
    String key;
    Color col;

    Vertexx(String k) {
        key = k;
    }

    @Override
    public int compareTo(Vertexx o) {
        return key.compareTo(o.key);
    }
}

class Edge {
    Vertexx u, v;
    int w;

    Edge(Vertexx u, Vertexx v, int w) {
        this.u = u;
        this.v = v;
        this.w = w;
    }

    @Override
    public String toString() {
        return u.key + "-" + v.key;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.split(" ");
        int n = Integer.parseInt(t[0]);
        Vertexx[] v = new Vertexx[n];
        for (int i = 0; i < n; i++) v[i] = new Vertexx("" + (char)('A'+i));

        ArrayList<Edge> edges = new ArrayList<>();
        Map<Vertexx, Set<Vertexx>> ust = new TreeMap<>();
        for (Vertexx x : v) ust.put(x, new TreeSet<>(List.of(x)));
        for (int i = 1; i < t.length; i++)
            edges.add(new Edge(v[t[i].charAt(0)-65],v[t[i].charAt(1)-65],Integer.parseInt(t[i].substring(2))));
        Set<Edge> original = new HashSet<>(edges);
        ArrayList<Edge> tree = e.Kruskal(edges, ust);
        if (tree.size() != n - 1 || !original.containsAll(tree)) return "invalid edges";
        Set<Vertexx> seen = new HashSet<>();
        seen.add(v[0]);
        int total = 0;
        for (Edge x : tree) total += x.w;
        for (int i = 0; i < n; i++)
            for (Edge x : tree) if (seen.contains(x.u) || seen.contains(x.v)) {
                seen.add(x.u); seen.add(x.v);
            }
        return seen.size() == n ? "" + total : "disconnected";
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P41");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P41 "))
            throw new IOException("Open the P41 folder and run Test.main in that folder.");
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
