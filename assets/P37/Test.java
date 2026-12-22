import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;

/*------------------------------------------------------------
【Programming Design】    Practice P37    广度优先搜索
--------------------------------------------------------------
Implement breadth-first search from the source.
void BFS(Map<Vertex, ArrayList<Vertex>> G, Vertex s)

首项为顶点数，顶点从 A 连续编号。其后为起点和有向边，按输入顺序访问邻接表。
输出可达顶点的访问顺序，每个键后跟一个空格。记录深度 d、父结点 pi，完成时置
黑。框架追加各黑色顶点的 键:深度:父键。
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
        e.BFS(G, v[t[1].charAt(0)-'A']);
        System.out.println();
        for (Vertex x : v)
            if (x.col == Color.BLACK)
                System.out.print(x.key + ":" + x.d + ":" + (x.pi == null ? "-" : x.pi.key) + " ");
        return null;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P37");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P37 "))
            throw new IOException("Open the P37 folder and run Test.main in that folder.");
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
