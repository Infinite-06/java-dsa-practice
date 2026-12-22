import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;

/*------------------------------------------------------------
【Programming Design】    Practice P51    深度优先搜索 · 递归访问
--------------------------------------------------------------
Implement recursive DFS-VISIT from a given vertex.
void dfsVisit(Map<Vertex, ArrayList<Vertex>> G, Vertex u)

输入为顶点数、起点、有向边。初始顶点均为白色，父结点为 null，时钟 time 为 0。
按输入顺序访问邻居，只访问起点可达部分。记录发现时间 d、完成时间 f 和
父结点 pi。发现和完成各递增一次时钟，首次发现时间为 1。
顶点从 A 连续编号，AB 表示 A 到 B 的边。框架按字母序输出已完成顶点的
键:d:f:父键，根的父键用 - 表示。无需自行打印。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    int time;
}

class Vertex implements Comparable<Vertex> {
    char key;
    Color col;
    int d, f;
    Vertex pi;

    Vertex(char k) {
        key = k;
        col = Color.WHITE;
        d = f = 0;
        pi = null;
    }

    public int compareTo(Vertex x) {
        if (key == x.key)
            return 0;
        return key < x.key ? -1 : 1;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.split(" ");
        Map<Vertex, ArrayList<Vertex>> G = new TreeMap<>();
        Vertex[] v = new Vertex[Integer.parseInt(t[0])];
        for (int i = 0; i < v.length; i++) {
            v[i] = new Vertex((char)('A' + i));
            G.put(v[i], new ArrayList<>());
        }
        for (int i = 2; i < t.length; i++)
            G.get(v[t[i].charAt(0)-'A']).add(v[t[i].charAt(1)-'A']);
        e.dfsVisit(G, v[t[1].charAt(0)-'A']);
        StringJoiner out = new StringJoiner(" ");
        for (Vertex x : v)
            if (x.col == Color.BLACK)
                out.add(x.key + ":" + x.d + ":" + x.f + ":" + (x.pi == null ? "-" : x.pi.key));
        return out.toString();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P51");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P51 "))
            throw new IOException("Open the P51 folder and run Test.main in that folder.");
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
