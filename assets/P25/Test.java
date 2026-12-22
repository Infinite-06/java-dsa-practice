import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P25    循环队列
--------------------------------------------------------------
Implement a circular queue using all cells.
public void Enqueue(double arg) throws Exception
public double Dequeue() throws Exception

首项为容量，数字表示加入，单独的 - 表示取出。满和空分别抛出消息为 Overflow、
Underflow 的 Exception。输出取出值和异常。容量为正。head = −1 表示空，tail = head 表示满。
数组可全部使用，读写下标到达末尾后回到 0。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    private double[] array;
    private int head, tail, size;

    public Exam(int size) {
        this.size = size;
        array = new double[size];
        head = -1;
        tail = 0;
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
            dir = dir.resolve("projects/P25");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P25 "))
            throw new IOException("Open the P25 folder and run Test.main in that folder.");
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
