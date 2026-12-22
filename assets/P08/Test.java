import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P08    最大堆下沉 · 1-based
--------------------------------------------------------------
Implement recursive MAX-HEAPIFY.
void maxHeapify(int[] a, int i, int heapSize)

堆的逻辑编号从 1 起，编号 i 对应 a[i−1]，堆大小为 heapSize。递归恢复最大堆性质。
仅当孩子更大时交换。两个孩子同为最大且大于父结点时优先左孩子。
普通输入由框架自底向上建堆，_ 表示空数组。另有 i heapSize | 数组 的单次下沉测试，
左右子树已成堆。仅处理前 heapSize 个元素，输出整个数组，堆外元素保持原样。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    void buildMaxHeap(int[] a, int heapSize) {
        for (int i = heapSize / 2; i >= 1; i--)
            maxHeapify(a, i, heapSize);
    }

    void swap(int[] a, int l, int r) {
        int tmp = a[l - 1];
        a[l - 1] = a[r - 1];
        a[r - 1] = tmp;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] parts = line.split(" [|] ");
        int[] a = ints(parts[parts.length - 1]);
        if (parts.length == 1) {
            e.buildMaxHeap(a, a.length);
        } else {
            int[] args = ints(parts[0]);
            e.maxHeapify(a, args[0], args[1]);
        }
        return Arrays.toString(a);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P08");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P08 "))
            throw new IOException("Open the P08 folder and run Test.main in that folder.");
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
