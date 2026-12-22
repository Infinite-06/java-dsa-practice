import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P33    BST 迭代查找
--------------------------------------------------------------
Return the matching node or null by following the BST search path.
TreeNode Search(int key)

输入首项为查询键，余下互异键按顺序建树。输出命中结点的键和父键，空用 #。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    private TreeNode root;

    void Insert(TreeNode x) {
        TreeNode y = null;
        TreeNode cur = root;
        while (cur != null) {
            y = cur;
            if (x.key < cur.key)
                cur = cur.left;
            else
                cur = cur.right;
        }

        x.parent = y;
        if (y == null)
            root = x;
        else if (x.key < y.key)
            y.left = x;
        else
            y.right = x;
    }
}

class TreeNode {
    int key;
    TreeNode parent, left, right;

    TreeNode() {
        key = 0;
        parent = left = right = null;
    }

    TreeNode(int x) {
        key = x;
        parent = left = right = null;
    }
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        int[] a = ints(line);
        for (int i = 1; i < a.length; i++) e.Insert(new TreeNode(a[i]));
        TreeNode x = e.Search(a[0]);
        return x == null ? "#" : x.key + " " + (x.parent == null ? "#" : x.parent.key);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P33");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P33 "))
            throw new IOException("Open the P33 folder and run Test.main in that folder.");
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
