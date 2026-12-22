import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P52    BST 结点删除
--------------------------------------------------------------
Delete node z in a BST using transplant and the inorder successor.
void Delete(TreeNode z)

输入为待删键和互异插入序列，目标存在。给定移接和最小值方法。两个孩子时用后继
替换，检查父指针并输出含 # 空标记的前序。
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

    TreeNode Search(int key) {
        TreeNode x = root;
        while (x != null) {
            if (key == x.key)
                return x;
            if (key < x.key)
                x = x.left;
            else
                x = x.right;
        }
        return null;
    }

    TreeNode Tree_Minimum(TreeNode x) {
        if (x.left != null)
            return Tree_Minimum(x.left);
        else
            return x;
    }

    TreeNode getRoot() { return root; }

    void transplant(TreeNode u, TreeNode v) {
        if (u.parent == null) root = v;
        else if (u == u.parent.left) u.parent.left = v;
        else u.parent.right = v;
        if (v != null) v.parent = u.parent;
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
        e.Delete(x);
        return encode(e.getRoot(), null);
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    static String encode(TreeNode u, TreeNode parent) {
        if (u == null) return "#";
        if (u.parent != parent) return "bad parent";
        return u.key + " " + encode(u.left, u) + " " + encode(u.right, u);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P52");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P52 "))
            throw new IOException("Open the P52 folder and run Test.main in that folder.");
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
