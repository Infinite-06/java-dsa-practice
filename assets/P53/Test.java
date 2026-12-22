import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P53    用两个栈实现队列
--------------------------------------------------------------
Implement FIFO with two stacks. Transfer elements only if the output stack
is empty.
void Enqueue(int x)
int Dequeue()

使用 Inbox、Outbox 的 push、pop 和 isEmpty。整数入队，- 出队。空队列抛出
NoSuchElementException("Underflow")。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    Deque<Integer> Inbox = new ArrayDeque<>(), Outbox = new ArrayDeque<>();
    // Retain aliases for submissions saved before 1.5.2.
    Deque<Integer> A = Inbox, B = Outbox;
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        ArrayList<String> a = new ArrayList<>();
        for (String s : line.split(" "))
            if (s.equals("-")) {
                try { a.add("" + e.Dequeue()); }
                catch (NoSuchElementException ex) { a.add(ex.getMessage()); }
            } else e.Enqueue(Integer.parseInt(s));
        return a.toString();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P53");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P53 "))
            throw new IOException("Open the P53 folder and run Test.main in that folder.");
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
