import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P26    哨兵链表插入与删除
--------------------------------------------------------------
Implement head insertion and deletion by node in a circular doubly linked
list.
public void insert(Node x)
public void delete(Node x)

输入首项为待删键，其余从左到右依次头插，再删除链表中首个匹配结点。删除 nil
不做操作。输出删除前后序列，检查双向链接。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    Node nil;
    public Exam() {
        nil = new Node();
        nil.pre = nil.nxt = nil;
    }

    public Node search(int key) {
        return searchHelper(key, nil.nxt);
    }

    private Node searchHelper(int key, Node now) {
        if (now == nil || now.key == key)
            return now;
        return searchHelper(key, now.nxt);
    }
}

class Node {
    int key;
    Node pre, nxt;

    public Node() {
        key = 0;
        pre = nxt = null;
    }

    public Node(int x) {
        key = x;
        pre = nxt = null;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line);
        for (int i = 1; i < a.length; i++) e.insert(new Node(a[i]));
        String before = show(e);
        if (before.equals("link error")) return before;
        e.delete(e.search(a[0]));
        return before + " -> " + show(e);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    static String show(Exam e) {
        ArrayList<Integer> a = new ArrayList<>();
        Node p = e.nil;
        do {
            if (p.nxt.pre != p || p.pre.nxt != p || a.size() > 100) return "link error";
            p = p.nxt;
            if (p != e.nil) a.add(p.key);
        } while (p != e.nil);
        return a.toString();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P26");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P26 "))
            throw new IOException("Open the P26 folder and run Test.main in that folder.");
        Files.deleteIfExists(check);
        String stamp = digest(src) + " " + digest(input);
        ArrayList<String> outputs = new ArrayList<>();
        int i = 0;
        for (String line : Files.readAllLines(input)) {
            String result;
            PrintStream console = System.out;
            ByteArrayOutputStream log = new ByteArrayOutputStream();
            try (PrintStream quiet = new PrintStream(log, true, java.nio.charset.StandardCharsets.UTF_8)) {
                System.setOut(quiet);
                result = test(line);
                if (result == null)
                    result = log.toString(java.nio.charset.StandardCharsets.UTF_8).strip()
                            .replaceAll("\\s*\\R\\s*", " / ");
            } catch (Exception | AssertionError | StackOverflowError err) {
                result = "ERROR " + err;
            } finally {
                System.setOut(console);
            }
            result = result.replace("\n", "\\n").replace("\r", "\\r");
            outputs.add(result);
            System.out.println((++i) + "   " + line + "   ->   " + result);
        }
        if (!stamp.equals(digest(src) + " " + digest(input)))
            throw new IOException("Files changed. Please run again.");
        Files.write(out, outputs);
        Files.writeString(check, stamp + " " + digest(out));
        System.out.println("Result file: " + out);
    }

    static String digest(Path path) throws Exception {
        byte[] data = Files.readAllBytes(path);
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(data));
    }
}
