import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P36    线性时间判定 BST
--------------------------------------------------------------
Validate a BST in O(n) using an inorder traversal.
boolean isBST_Fast(TreeNode x)
boolean checkHelper(TreeNode pre, TreeNode x)

每个结点的左子树所有键 ≤ 该结点的键，右子树所有键 ≥ 该结点的键。
用独立的 TreeNode pre 记录中序遍历的上一个键。各层递归共享同一个 pre，
通过 pre.key 读取和更新键值。不要修改原树。输入是带 # 空标记的前序序列。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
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
        return "" + e.isBST_Fast(read(new Scanner(line)));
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
            dir = dir.resolve("projects/P36");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P36 "))
            throw new IOException("Open the P36 folder and run Test.main in that folder.");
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
