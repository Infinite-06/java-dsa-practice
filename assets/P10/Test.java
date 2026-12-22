import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P10    数据流最小 k 项
--------------------------------------------------------------
Update a full max heap to keep the k smallest values seen so far.
void maintain(int[] a, int k, int num)

只补全 maintain 方法，包含声明。保留 Begin、End 和其余框架。
首项为 k ≥ 1，随后是数据流，重复值分别计数。框架用前 k 项建好最大堆。
不足 k 项时全部保留。堆满后，每读入一个 num，框架调用一次 maintain。

若 num ≥ a[0]，直接丢弃，堆不变。
若 num < a[0]，用 num 替换堆顶，然后从根调用一次 maxHeapify(a, 1, k)。
框架已提供下沉操作，逻辑编号从 1 起，堆顶存放在 a[0]。
每次更新最多 O(log k)。框架最终将保留的数按升序输出。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO

    /********** End **********/

    void maxHeapify(int[] a, int i, int heapSize) {
        int l = 2 * i, r = 2 * i + 1;
        int largest;
        if (l <= heapSize && a[l - 1] > a[i - 1])
            largest = l;
        else
            largest = i;
        if (r <= heapSize && a[r - 1] > a[largest - 1])
            largest = r;
        if (largest != i) {
            swap(a, i, largest);
            maxHeapify(a, largest, heapSize);
        }
    }

    void swap(int[] a, int i, int j) {
        int t = a[i - 1];
        a[i - 1] = a[j - 1];
        a[j - 1] = t;
    }
}

public class Test {
    static class Probe extends Exam {
        int calls;
        boolean inside, valid;
        int[] heap, expected;
        @Override public void maxHeapify(int[] a, int i, int heapSize) {
            if (inside) {
                super.maxHeapify(a, i, heapSize);
                return;
            }
            if (expected != null) {
                calls++;
                if (a != heap || i != 1 || heapSize != heap.length || !Arrays.equals(a, expected)) {
                    valid = false;
                    return;
                }
            }
            inside = true;
            try { super.maxHeapify(a, i, heapSize); }
            finally { inside = false; }
        }
    }

    static boolean isHeap(int[] a) {
        for (int i = 1; i < a.length; i++)
            if (a[(i - 1) / 2] < a[i]) return false;
        return true;
    }

    static String test(String line) {
        int[] input = ints(line);
        int k = input[0], size = Math.min(k, input.length - 1);
        int[] a = Arrays.copyOfRange(input, 1, size + 1);
        Probe e = new Probe();
        for (int i = size / 2; i >= 1; i--) e.maxHeapify(a, i, size);
        e.heap = a;
        if (!isHeap(a)) return "invalid initial max heap";
        for (int j = size + 1; j < input.length; j++) {
            int num = input[j];
            boolean replace = num < a[0];
            e.expected = a.clone();
            if (replace) e.expected[0] = num;
            e.calls = 0;
            e.valid = true;
            e.maintain(a, k, num);
            if (!replace) {
                if (e.calls != 0 || !Arrays.equals(a, e.expected)) return "expected discard";
            } else if (!e.valid || e.calls != 1) return "expected one root heapify";
            if (!isHeap(a)) return "invalid heap after update";
        }
        Arrays.sort(a);
        return Arrays.toString(a);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P10");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P10 "))
            throw new IOException("Open the P10 folder and run Test.main in that folder.");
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
