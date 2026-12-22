import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P10    数据流最小 k 项
--------------------------------------------------------------
Keep the k smallest values observed so far in a max heap.
void offer(Heap q, int k, int num)

输入首项 k ≥ 1，其余为数据流。q 的容量为 k+1。每读入一项调用一次，框架按升
序展示最终保留项，允许重复。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

class Heap {
    private int a[];
    private int heapSize;
    private int MaxSize;

    public Heap(int MaxSize) {
        this.MaxSize = MaxSize;
        a = new int[MaxSize + 1];
        heapSize = 0;
    }

    public int size() {
        return heapSize;
    }

    public int top() {
        return a[0];
    }

    public void push(int x) {
        if (heapSize == MaxSize)
            return;
        heapSize++;
        a[heapSize - 1] = x;
        up(heapSize);
    };

    public void pop() {
        swap(1, heapSize);
        heapSize--;
        down(1);
    }

    private void up(int i) {
        while (i > 1) {
            int fa = i / 2;
            if (a[fa - 1] < a[i - 1])
                swap(fa, i);
            else
                break;
            i = fa;
        }
    }

    private void down(int i) {
        while (true) {
            int l = i * 2, r = i * 2 + 1, j = i;
            if (l <= heapSize && a[l - 1] > a[j - 1])
                j = l;
            if (r <= heapSize && a[r - 1] > a[j - 1])
                j = r;
            if (i == j)
                break;
            swap(i, j);
            i = j;
        }
    }

    private void swap(int i, int j) {
        int tmp = a[i - 1];
        a[i - 1] = a[j - 1];
        a[j - 1] = tmp;
    }

}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line);
        Heap q = new Heap(a[0] + 1);
        for (int i = 1; i < a.length; i++) e.offer(q, a[0], a[i]);
        int[] b = new int[q.size()];
        for (int j = b.length - 1; j >= 0; j--) { b[j] = q.top(); q.pop(); }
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
