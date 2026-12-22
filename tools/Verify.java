import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.tools.ToolProvider;

/** Compiles only reference solutions in a separate scratch directory. */
public class Verify {
    static int check(Engine.Task task, Path temp) throws Exception {
        Path dir = Files.createDirectory(temp.resolve(task.id()));
        String ref = task.template().replace("// TODO", task.answer());
        Path file = Files.writeString(dir.resolve("Test.java"), ref);
        Files.writeString(dir.resolve("input.dat"), task.get("input.dat"));
        var c = ToolProvider.getSystemJavaCompiler();
        if (c.run(null,null,null,"--release","17","-encoding","UTF-8","-proc:none","-d",
                dir.toString(),file.toString()) != 0) throw new AssertionError(task.id());
        var child = new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java.exe").toString(),
                "-Xmx96m","-cp",".","Test").directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(dir.resolve("run.log").toFile()).start();
        if (!child.waitFor(25,TimeUnit.SECONDS)) {
            child.destroyForcibly().waitFor();
            throw new AssertionError("timeout " + task.id());
        }
        if (child.exitValue()!=0) throw new AssertionError("execution " + task.id());
        var result = Engine.grade(task, dir);
        if (result.total()!=10 || result.sim()!=100 || result.passed()!=task.cases().size())
            throw new AssertionError(task.id()+" "+result);
        return result.passed();
    }

    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory(Path.of(args[0]),"verify-");
        var programs = Engine.tasks(true);
        var choices = Engine.tasks(false);
        var ids = new HashSet<String>();
        for (var q : choices) {
            if (!ids.add(q.id()) || q.data().length!=10 || q.correct()<0 || q.correct()>3 ||
                    new HashSet<>(Arrays.asList(q.data()).subList(4,8)).size()!=4 ||
                    q.explanation().isBlank()) throw new AssertionError(q.id());
        }
        var pool = Executors.newFixedThreadPool(3);
        var checks = new ArrayList<Future<Integer>>();
        for (var q : programs) {
            if (!ids.add(q.id()) || !q.id().matches("P[0-9]+")) throw new AssertionError(q.id());
            checks.add(pool.submit(()->check(q,temp)));
        }
        pool.shutdown();
        int count=0;
        for (var f: checks) count+=f.get();
        System.out.printf("OK: %d programs, %d test cases, %d choice items%n",programs.size(),count,choices.size());
        try (var files=Files.walk(temp)) {
            for (Path p:files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
