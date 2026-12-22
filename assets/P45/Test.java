import java.io.*;
import java.nio.file.*;
import java.util.*;

/*------------------------------------------------------------
【Programming Design】    Practice P45    地下城游戏
--------------------------------------------------------------
Find the minimum initial health needed to reach the bottom-right cell
alive.
public int calculateMinimumHP(int[][] dungeon)

从左上出发，只能向右或下。进入每格立即加上格值，生命值始终 ≥ 1。行间分号，
行内空格。原地更新 dungeon，不另开二维表。null 或空矩阵返回 0，
输入 null、_ 和 [] 分别表示空引用、零行和零列。
补全上列方法，包含方法声明。保留 Begin、End 和其余框架。
------------------------------------------------------------*/

class Exam {
    /**********Begin**********/

    // TODO


    /********** End **********/
}

public class Test {
    static String test(String line) throws Exception {
        Exam e = new Exam();
        if (line.equals("null")) return "" + e.calculateMinimumHP(null);
        if (line.equals("_")) return "" + e.calculateMinimumHP(new int[0][0]);
        if (line.equals("[]")) return "" + e.calculateMinimumHP(new int[1][0]);
        String[] t = line.split(";");
        int[][] a = new int[t.length][];
        for (int i = 0; i < a.length; i++) a[i] = ints(t[i]);
        int result = e.calculateMinimumHP(a);
        return a[0][0] == result ? "" + result : "update dungeon in place";
    }

    static int[] ints(String s) {
        if (s.equals("_")) return new int[0];
        return Arrays.stream(s.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(dir.resolve("Test.java")))
            dir = dir.resolve("projects/P45");
        Path src = dir.resolve("Test.java"), input = dir.resolve("input.dat");
        Path out = dir.resolve("output.dat"), check = dir.resolve("output.check");
        if (!Files.exists(src) || !Files.readString(src).contains("Practice P45 "))
            throw new IOException("Open the P45 folder and run Test.main in that folder.");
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
