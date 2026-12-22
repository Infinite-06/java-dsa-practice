import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P10    数据流最大 k 项
--------------------------------------------------------------
Keep the k largest values seen so far using a min heap.
void offer(Heap q, int k, int num)

首项是 k ≥ 1，随后是数据流。q 为容量 k+1 的最小堆。每读入一个整数调用一次
offer，保留到目前为止最大的 k 项，不足 k 项则全保留。框架按升序输出，允许重复。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Heap {
    private final int[] a;
    private int heapSize;

    Heap(int capacity) { a = new int[capacity + 1]; }
    int size() { return heapSize; }
    int top() { return a[1]; }

    void push(int key) {
        a[++heapSize] = Integer.MAX_VALUE;
        decreaseKey(heapSize, key);
    }

    private void decreaseKey(int i, int key) {
        if (key > a[i]) throw new IllegalArgumentException();
        a[i] = key;
        while (i > 1 && a[i / 2] > a[i]) {
            swap(i / 2, i);
            i /= 2;
        }
    }

    void pop() {
        if (heapSize == 0) throw new NoSuchElementException();
        a[1] = a[heapSize--];
        minHeapify(1);
    }

    private void minHeapify(int i) {
        int l = 2 * i, r = l + 1, smallest = i;
        if (l <= heapSize && a[l] < a[i]) smallest = l;
        if (r <= heapSize && a[r] < a[smallest]) smallest = r;
        if (smallest != i) {
            swap(i, smallest);
            minHeapify(smallest);
        }
    }

    private void swap(int i, int j) {
        int temp = a[i];
        a[i] = a[j];
        a[j] = temp;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line);
        Heap q = new Heap(a[0] + 1);
        for (int i = 1; i < a.length; i++) e.offer(q, a[0], a[i]);
        int[] b = new int[q.size()];
        for (int j = 0; j < b.length; j++) { b[j] = q.top(); q.pop(); }
        return Arrays.toString(b);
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
