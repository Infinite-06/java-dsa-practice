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

    static void require(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    static void referenceRun(Path temp,ExamSession exam,Engine.Task q)throws Exception{
        for(String name:List.of("Test.java","input.dat","output.dat","output.check"))
            Files.copy(temp.resolve(q.id()).resolve(name),exam.dir(q).resolve(name),StandardCopyOption.REPLACE_EXISTING);
    }
    static void editorChecks(Path temp)throws Exception{
        Path install=Files.createDirectories(temp.resolve("自定义安装/Microsoft VS Code"));
        Path bin=Files.createDirectory(install.resolve("bin"));
        Path exe=Files.createFile(install.resolve("Code.exe"));
        Files.createFile(bin.resolve("code.cmd"));
        String path=temp+java.io.File.pathSeparator+"\""+bin+"\"";
        for(String key:List.of("Path","PATH","path")){
            require(Practice.findEditor(Map.of(key,path)).orElseThrow().equals(exe),"VS Code lookup "+key);
        }
        require(Practice.findEditor(Map.of("ProgramFiles",install.getParent().toString())).orElseThrow().equals(exe),"VS Code fallback");
        require(Practice.findEditor(Map.of()).isEmpty(),"missing VS Code");
        System.out.println("OK: VS Code Path, PATH, path, custom install, fallback and missing editor");
    }
    static void examChecks(Path temp)throws Exception{
        Path home=Files.createDirectory(temp.resolve("practice"));
        Path keep=Files.writeString(home.resolve("original.txt"),"keep");
        Path saved=Files.createDirectories(home.resolve("projects/P01")).resolve("Test.java");
        Files.writeString(saved,"practice work");
        Files.writeString(home.resolve("progress.properties"),"last=Q20");
        Files.writeString(Files.createDirectories(home.resolve("backups/P01")).resolve("Test.java.txt"),"old");
        for(int n=0;n<50;n++){
            var draw=ExamSession.draw();
            require(draw.stream().map(Engine.Task::id).distinct().count()==18 && draw.size()==18,"duplicate question");
            for(int i=0;i<18;i++)require(draw.get(i).program()==(i>=10),"wrong section");
        }
        var exam=ExamSession.begin(home);
        require(exam.elapsed(exam.start+3661000).equals("01:01:01"),"elapsed time");
        for(var q:exam.paper){
            if(!q.program()){
                exam.choose(q,(q.correct()+1)%4);
                exam.choose(q,q.correct());
            }else{
                require(exam.status(q).equals("未答")&&Files.exists(exam.dir(q).resolve(".vscode/launch.json")),"blank exam");
                referenceRun(temp,exam,q);
                require(exam.status(q).equals("已运行"),"saved run");
            }
        }
        var resumed=ExamSession.history(home).get(0);
        require(!resumed.finished()&&resumed.start==exam.start&&resumed.paper.toString().equals(exam.paper.toString()),"resume");
        resumed.submit(exam.start+7262000);
        require(resumed.total().equals("100.00")&&resumed.subtotal(false).equals("20")&&resumed.subtotal(true).equals("80.00"),"100 points");
        var code=resumed.paper.get(10);
        Files.writeString(resumed.dir(code).resolve("Test.java"),"edited after submission");
        resumed.submit(exam.start+8200000);
        var frozen=ExamSession.history(home).get(0);
        require(frozen.elapsed(0).equals("02:01:02")&&frozen.total().equals("100.00")&&frozen.report(code).contains(code.answer()),"frozen report");
        try{
            frozen.choose(frozen.paper.get(0),1);
            throw new AssertionError("editing submitted exam");
        }catch(IllegalStateException expected){}
        var mixed=ExamSession.begin(home);
        var correct=mixed.paper.get(0);
        mixed.choose(correct,correct.correct());
        mixed.choose(mixed.paper.get(1),(mixed.paper.get(1).correct()+2)%4);
        var valid=mixed.paper.get(10);
        var stale=mixed.paper.get(11);
        referenceRun(temp,mixed,valid);
        referenceRun(temp,mixed,stale);
        Files.writeString(mixed.dir(stale).resolve("Test.java"),"\n",StandardOpenOption.APPEND);
        require(mixed.status(stale).equals("待检查"),"stale file");
        mixed.submit(System.currentTimeMillis());
        require(mixed.total().equals("12.00")&&mixed.report(stale).contains("过期"),"mixed 2 + 10");
        var empty=ExamSession.begin(home);
        empty.submit(System.currentTimeMillis());
        require(empty.total().equals("0.00")&&ExamSession.history(home).size()==3,"empty submission and history");
        require(Files.readString(saved).equals("practice work"),"practice isolation");
        javax.swing.SwingUtilities.invokeAndWait(()->{
            Practice.look();
            var panel=new ExamPanel(frozen);
            require(panel.index==-1,"summary");
            for(int i=0;i<18;i++){
                panel.numbers[i].doClick(0);
                require(panel.index==i,"navigation");
                panel.tab=i<10?1:3;panel.render();
            }
        });
        require(PracticeFiles.restore(home)==null,"restore cleanup");
        for(String name:List.of("exams","backups","progress.properties"))
            require(Files.notExists(home.resolve(name)),"reset "+name);
        for(var q:Engine.tasks(true)){
            Path dir=home.resolve("projects").resolve(q.id());
            require(Files.readString(dir.resolve("Test.java")).equals(q.template()) &&
                    Files.readString(dir.resolve("input.dat")).equals(q.get("input.dat")) &&
                    Files.isRegularFile(dir.resolve(".vscode/launch.json")) &&
                    Files.notExists(dir.resolve("output.dat")),"reset "+q.id());
        }
        require(Files.readString(keep).equals("keep"),"unrelated file");
        require(Engine.extract("/********** Begin **********/abc/**********End**********/").equals("abc"),"formatted markers");
        System.out.println("OK: 50 draws, resume, timer, 100/12/0 points, frozen reports, navigation, reset and isolation");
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
        editorChecks(temp.toAbsolutePath());
        examChecks(temp);
        try (var files=Files.walk(temp)) {
            for (Path p:files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
