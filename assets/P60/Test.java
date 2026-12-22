import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P60    循环队列 · 预留空位
--------------------------------------------------------------
Implement a circular queue with one unused slot.
public void Enqueue(double x) throws Exception
public double Dequeue() throws Exception

首项 size 是队列容量。后续数字表示入队，单独的 - 表示出队。
输出出队值和异常消息。满时入队抛出 Exception("Overflow")，
空时出队抛出 Exception("Underflow")。异常操作不得改变队列。

数组长度为 size + 1，始终预留一个空位。非空时 head 指向队首，
tail 指向队尾的下一格。head == tail 表示空，tail 再走一步
就碰到 head 表示满。下标到达末尾后回到 0。两种操作均须为 O(1)。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO

    /********** End **********/

    private double data[];
    private int head;
    private int tail;

    public Exam(int size) {
        head = 0;
        tail = 0;
        data = new double[size + 1];
    }
    Exam() { this(1); }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.split(" ");
        e = new Exam(Integer.parseInt(t[0]));
        ArrayList<String> res = new ArrayList<>();
        for (int i = 1; i < t.length; i++) {
            try {
                if (t[i].equals("-")) res.add("" + e.Dequeue());
                else e.Enqueue(Double.parseDouble(t[i]));
            } catch (Exception ex) { res.add(ex.getMessage()); }
        }

        return res.toString();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P60");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P60 "))
            throw new IOException("Open the P60 folder and run Test.main in that folder.");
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
