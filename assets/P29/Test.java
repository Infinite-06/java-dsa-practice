import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P29    链式队列
--------------------------------------------------------------
Implement a linked queue.
public void Enqueue(int x)
public int Dequeue()
public boolean empty()

按输入顺序依次加入所有整数，再取至空，额外取一次。空时抛出
NoSuchElementException("Underflow")。_ 为空。已给 insert 和 take。
insert(x, pos) 在 pos 后插入，take() 取出首结点。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    Node2 nil;
    public Exam() {
        nil = new Node2();
        nil.prev = nil.next = nil;
    }

    public void insert(Node2 x) {
        x.next = nil.next;
        nil.next.prev = x;
        nil.next = x;
        x.prev = nil;
    }

    public void delete(Node2 x) {
        x.prev.next = x.next;
        x.next.prev = x.prev;
    }

    public int take() {
        int res = nil.next.key;
        delete(nil.next);
        return res;
    }

    public void insert(Node2 x, Node2 pos) {
        x.next = pos.next;
        pos.next.prev = x;
        pos.next = x;
        x.prev = pos;
    }
}

class Node2 {
    int key;
    Node2 prev, next;

    public Node2() {
        key = 0;
        prev = next = null;
    }

    public Node2(int x) {
        key = x;
        prev = next = null;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        for (int x : ints(line)) e.Enqueue(x);
        ArrayList<String> b = new ArrayList<>();
        while (!e.empty() && b.size() < 100) b.add("" + e.Dequeue());
        try { b.add("" + e.Dequeue()); }
        catch (NoSuchElementException ex) { b.add(ex.getMessage()); }
        return b.toString();
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P29");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P29 "))
            throw new IOException("Open the P29 folder and run Test.main in that folder.");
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
