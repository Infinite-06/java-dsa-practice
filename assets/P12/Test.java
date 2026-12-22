import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P12    十进制基数排序
--------------------------------------------------------------
Implement decimal LSD radix sort and stable counting sort by digit.
void radixSort(int a[])
int[] countingSort(int a[], int idx)
int numberdigit(int a, int n)

输入为非负 int，_ 表示空数组。不得调用库排序。
radixSort 用最大值反复除以 10 确定位数，从个位向高位依次调用 countingSort，
每一趟将结果写回 a，最终使原数组升序。
countingSort 仅按第 idx 位稳定升序排列，返回新数组，不修改输入。
numberdigit 返回整数 a 的第 n 位。idx 和 n 均从 0 开始，0 表示个位，
1 表示十位，9 表示十亿位，缺位按 0 处理。
普通输入测试完整排序。digit idx | 数组 测单趟排序，get a n 测取位。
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
            int idx = Integer.parseInt(parts[0].substring(6));
            int[] a = ints(parts[1]), before = a.clone();
            int[] b = e.countingSort(a, idx);
            if (b == a || !Arrays.equals(a, before)) return "input changed";
            return Arrays.toString(b);
        }
        int[] a = ints(line);
        e.radixSort(a);
        return Arrays.toString(a);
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
