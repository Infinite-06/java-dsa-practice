import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;

/*------------------------------------------------------------
【Programming Design】    Practice P38    深度优先搜索 · 迭代出栈标记
--------------------------------------------------------------
Implement the iterative DFS pseudocode. Mark each vertex only upon its
first pop.
void DFS(Map<Vertex, ArrayList<Vertex>> G, Vertex s)

顶点从 A 起连续编号。输入顶点数、起点、按顺序给出的有向边。仅当出栈时仍未发
现才标记、打印键和空格，并按输入顺序压入仍为白色的邻居。
在方法开头遍历 G.keySet()，重置顶点的颜色、d 和 pi。图上可能有旧标记。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Vertex implements Comparable<Vertex> {
    char key;
    Color col;
    int d;
    Vertex pi;

    Vertex(char k) {
        key = k;
        col = Color.WHITE;
        d = Integer.MAX_VALUE;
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
        // A previous traversal may have left marks on the graph.
        for (Vertex x : v) {
            x.col = Color.BLACK;
            x.d = -1;
            x.pi = x;
        }
        e.DFS(G, v[t[1].charAt(0)-'A']);
        return null;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P38");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P38 "))
            throw new IOException("Open the P38 folder and run Test.main in that folder.");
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
