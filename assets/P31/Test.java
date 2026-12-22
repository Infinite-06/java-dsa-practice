import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P31    三种递归遍历
--------------------------------------------------------------
Implement preorder, inorder and postorder traversal recursively.
void travelByPreorder(TreeNode root)
void travelByInorder(TreeNode root)
void travelByPostorder(TreeNode root)

输入为前序;中序，键为互异的大写字母，_ 表示空串。每次访问 print 键和一个空格，
不换行。框架分行调用三种遍历。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/

    TreeNode buildTreeByInorderAndPreorder(String pre, String in) {
        if (pre.length() <= 0)
            return null;
        char rt = pre.charAt(0);
        int idx = in.indexOf(rt);
        String leftIn = in.substring(0, idx);
        String rightIn = in.substring(idx + 1);
        String leftPre = pre.substring(1, 1 + leftIn.length());
        String rightPre = pre.substring(1 + leftIn.length());
        TreeNode Ltree = buildTreeByInorderAndPreorder(leftPre, leftIn);
        TreeNode Rtree = buildTreeByInorderAndPreorder(rightPre, rightIn);
        TreeNode root = new TreeNode(rt);
        root.left = Ltree;
        root.right = Rtree;
        return root;
    }
}

class TreeNode {
    char key;
    TreeNode left, right;

    TreeNode() {
        left = right = null;
        key = '\0';
    }

    TreeNode(char x) {
        left = right = null;
        key = x;
    }

}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        String[] t = line.replace("_", "").split(";", -1);
        TreeNode root = e.buildTreeByInorderAndPreorder(t[0], t[1]);
        e.travelByPreorder(root);
        System.out.println();
        e.travelByInorder(root);
        System.out.println();
        e.travelByPostorder(root);
        return null;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P31");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P31 "))
            throw new IOException("Open the P31 folder and run Test.main in that folder.");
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
