import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P35    BST 前驱
--------------------------------------------------------------
Implement the inorder predecessor and the subtree maximum.
TreeNode Predecessor(TreeNode node)
TreeNode Tree_Maximum(TreeNode x)

普通输入为目标键和互异的插入序列。返回目标结点的中序前驱，
不存在时返回 null，显示为 #。有左子树时调用 Tree_Maximum。

以 max 开头的输入单独测试 Tree_Maximum。其后依次是子树根的键
和整棵树的插入序列。请递归返回以 x 为根的子树中键最大的结点，
范围包括 x 本身。两种输入都保证目标存在。请返回树中的原结点。
补全两个方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    private TreeNode root;

    void Insert(TreeNode z) {
        TreeNode y = null;
        TreeNode x = root;
        while (x != null) {
            y = x;
            if (z.key < x.key)
                x = x.left;
            else
                x = x.right;
        }

        z.parent = y;
        if (y == null)
            root = z;
        else if (z.key < y.key)
            y.left = z;
        else
            y.right = z;
    }

    TreeNode Search(int k) {
        TreeNode x = root;
        while (x != null && k != x.key) {
            if (k < x.key)
                x = x.left;
            else
                x = x.right;
        }
        return x;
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
        boolean subtree = line.startsWith("max ");
        int[] a = ints(subtree ? line.substring(4) : line);
        for (int i = 1; i < a.length; i++) e.Insert(new TreeNode(a[i]));
        TreeNode x = e.Search(a[0]);
        TreeNode y = subtree ? e.Tree_Maximum(x) : e.Predecessor(x);
        if (y != null && e.Search(y.key) != y) return "INVALID NODE";
        return y == null ? "#" : "" + y.key;
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P35");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P35 "))
            throw new IOException("Open the P35 folder and run Test.main in that folder.");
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
