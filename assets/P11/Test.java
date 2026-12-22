import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P11    计数排序
--------------------------------------------------------------
Return a new sorted array using stable counting sort.
int[] countingSort(int a[])

0 ≤ a[i] ≤ 10000，_ 表示空数组。返回新的升序数组，不能修改原数组。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line), copy = a.clone();
        int[] b = e.countingSort(a);
        if (b == a || !Arrays.equals(a, copy)) return "input changed";
        return Arrays.toString(b);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P11");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P11 "))
            throw new IOException("Open the P11 folder and run Test.main in that folder.");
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
