import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P47    最大子数组 · 分治
--------------------------------------------------------------
Implement both divide and conquer and the crossing subarray search.
int[] MaximumSubarray(int[] a, int low, int high)
int[] MaximumCrossingSubarray(int[] a, int low, int mid, int high)

返回 {左下标, 右下标, 最大和}，下标从 0 起，区间闭合，子数组非空。
主方法递归比较左、右和跨中点三段，同和时依次优先左段、右段、跨中点段。
跨中点段必须同时包含 mid 和 mid+1。向两侧扫描，和相等时保留离中点更近的端点。
普通输入测试整个数组。cross low mid high | 数组 单独测试指定区间的跨中点段。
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
        if (line.startsWith("cross ")) {
            String[] pair = line.split(" [|] ");
            int[] range = ints(pair[0].substring(6));
            return Arrays.toString(e.MaximumCrossingSubarray(ints(pair[1]), range[0], range[1], range[2]));
        }
        int[] a = ints(line);
        return Arrays.toString(e.MaximumSubarray(a, 0, a.length - 1));
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P47");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P47 "))
            throw new IOException("Open the P47 folder and run Test.main in that folder.");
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
