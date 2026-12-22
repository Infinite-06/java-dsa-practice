import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P27    链表递归查找
--------------------------------------------------------------
Use recursion to search a circular list starting at now.
private Node searchHelper(int key, Node now)

首项为待查键，其余为从头到尾的键。返回首个命中结点，否则返回 nil。输出从 0
起的位置或 nil。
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

    public void insert(Node x) {
        x.nxt = nil.nxt;
        x.pre = nil;
        nil.nxt.pre = x;
        nil.nxt = x;
    }

    public Node search(int key) {
        return searchHelper(key, nil.nxt);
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
        ArrayList<Node> nodes = new ArrayList<>();
        for (int i = a.length - 1; i > 0; i--) {
            Node x = new Node(a[i]);
            e.insert(x);
            nodes.add(0, x);
        }
        Node x = e.search(a[0]);
        return x == e.nil ? "nil" : "" + nodes.indexOf(x);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P27");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P27 "))
            throw new IOException("Open the P27 folder and run Test.main in that folder.");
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
