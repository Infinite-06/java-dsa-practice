import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P12    十进制基数排序
--------------------------------------------------------------
Implement decimal LSD radix sort using stable counting sort.
int[] RadixSortDec(int[] A)
int[] CountingSort(int[] A, int num)
int numberdigit(int a, int n)

A 包含非负 int，_ 表示空数组。不得调用库排序。
RadixSortDec 返回升序数组。用最大值反复除以 10 确定位数，从个位开始，
逐位调用 CountingSort。空数组或全零数组可直接返回。
CountingSort 按第 num 位稳定升序排列，返回新数组，保留输入。
numberdigit 返回第 n 位的数字。位号为 1 至 10，个位是第 1 位，缺位按 0。
普通输入测试完整排序。digit num | 数组 测单趟排序，get a n 测取位。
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
        if (line.startsWith("get ")) {
            int[] pair = ints(line.substring(4));
            return "" + e.numberdigit(pair[0], pair[1]);
        }
        if (line.startsWith("digit ")) {
            String[] parts = line.split(" [|] ");
            int num = Integer.parseInt(parts[0].substring(6));
            int[] a = ints(parts[1]), before = a.clone();
            int[] b = e.CountingSort(a, num);
            if (b == a || !Arrays.equals(a, before)) return "input changed";
            return Arrays.toString(b);
        }
        return Arrays.toString(e.RadixSortDec(ints(line)));
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P12");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P12 "))
            throw new IOException("Open the P12 folder and run Test.main in that folder.");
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
