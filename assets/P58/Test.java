import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P58    哨兵链表查找 · 递归
--------------------------------------------------------------
Search a circular list recursively using its sentinel.
CNode Search(CNode nil, int x)
CNode searchHelper(CNode current, CNode nil, int x)

在带哨兵 nil 的双向循环链表中查找第一个键为 x 的原结点，查找失败返回 nil。
Search 从第一个结点开始调用 searchHelper。辅助方法从 current 向后递归查找。
不得使用循环，不修改链表。输入为 x 和按顺序排列的键，输出为从 0 起的位置或 nil。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO

    /********** End **********/
}

class CNode {
    CNode prev, next;
    int key;
    CNode(int arg) {
        key = arg;
        next = prev = this;
    }
    public String toString() { return "" + key; }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line);
        CNode nil = new CNode(0);
        ArrayList<CNode> nodes = new ArrayList<>();
        for (int i = 1; i < a.length; i++) {
            CNode x = new CNode(a[i]);
            x.prev = nil.prev;
            x.next = nil;
            nil.prev.next = x;
            nil.prev = x;
            nodes.add(x);
        }
        CNode hit = e.Search(nil, a[0]);
        return hit == nil ? "nil" : "" + nodes.indexOf(hit);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P58");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P58 "))
            throw new IOException("Open the P58 folder and run Test.main in that folder.");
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
