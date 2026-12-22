import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P43    Dijkstra 最短路径
--------------------------------------------------------------
Implement Dijkstra on a directed graph.
void Dijktra(Map<Vertexx, Map<Vertexx, Integer>> G, Vertexx R)

第一项为顶点数，从 A 连续编号。AB4 表示边 AB 权重 4，权值为 0 到 99。有向图，
源点 A。设置 key 为距离、pi 为前驱，按字母序输出距离。不可达保留
Integer.MAX_VALUE，前驱为 null。保留作业方法名。
框架先从末顶点运行，再用同一张图从 A 运行。每次都要重置所有顶点的 key、pi。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Vertexx implements Comparable<Vertexx> {
    String name;
    int key;
    Vertexx pi;

    Vertexx(String x) {
        key = Integer.MAX_VALUE;
        name = x;
        pi = null;
    }

    public int compareTo(Vertexx o) {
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
        Vertexx[] v = new Vertexx[n];
        for (int i = 0; i < n; i++) v[i] = new Vertexx("" + (char)('A'+i));

        Map<Vertexx, Map<Vertexx, Integer>> G = new TreeMap<>();
        for (Vertexx x : v) G.put(x, new TreeMap<>());
        for (int i = 1; i < t.length; i++) {
            Vertexx a = v[t[i].charAt(0)-65], b = v[t[i].charAt(1)-65];
            int w = Integer.parseInt(t[i].substring(2));
            G.get(a).put(b,w);

        }
        e.Dijktra(G, v[n - 1]);
        e.Dijktra(G, v[0]);

        int[] d = new int[n];
        for (int i = 0; i < n; i++) {
            Vertexx x = v[i];
            d[i] = x.key;
            if (i == 0 || x.key == Integer.MAX_VALUE) {
                if (x.pi != null) return "parent error";
            } else {
                for (int j = 0; j < n && x != v[0]; j++) {
                    if (x.pi == null || x.pi.key == Integer.MAX_VALUE ||
                        x.key != x.pi.key + G.get(x.pi).get(x)) return "parent error";
                    x = x.pi;
                }
                if (x != v[0]) return "cycle";
            }
        }
        return Arrays.toString(d);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P43");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P43 "))
            throw new IOException("Open the P43 folder and run Test.main in that folder.");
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
