import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P59    判定 BST · 普通递归
--------------------------------------------------------------
Validate a BST recursively using subtree extrema.
boolean IsBST(TreeNode root)

按课件普通方法逐结点检查左子树最大键和右子树最小键，递归判断两棵子树。
框架提供 Tree_Maximum 和 Tree_Minimum，传入非空子树，返回对应结点。
左子树的所有键须 ≤ 根键，右子树的所有键须 ≥ 根键。空树合法。
输入是带 # 空标记的前序序列。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    TreeNode Tree_Maximum(TreeNode x) {
        while (x.right != null)
            x = x.right;
        return x;
    }

    TreeNode Tree_Minimum(TreeNode x) {
        while (x.left != null)
            x = x.left;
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
        return "" + e.IsBST(read(new Scanner(line)));
    }

    static TreeNode read(Scanner in) {
        String t = in.next();
        if (t.equals("#")) return null;
        TreeNode x = new TreeNode(Integer.parseInt(t));
        x.left = read(in);
        x.right = read(in);
        return x;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P59");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P59 "))
            throw new IOException("Open the P59 folder and run Test.main in that folder.");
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
