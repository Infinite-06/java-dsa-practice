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
        var log=Files.readAllLines(dir.resolve("run.log"));
        require(log.equals(List.of(task.cases().get(0)+"  ->  "+task.expected().get(0))),"one example "+task.code());
        require(new HashSet<>(task.cases()).size()==task.cases().size(),"duplicate "+task.code());
        var result = Engine.grade(task, dir);
        for(int i=0;i<task.cases().size();i++)
            if(!result.got().get(i).equals(task.expected().get(i)))
                throw new AssertionError(task.code()+" "+task.cases().get(i)+" expected "+task.expected().get(i)+" got "+result.got().get(i));
        require(Practice.reportText(task,result,"projects/").contains("超过 50%"),"grading rule");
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
    static void courseChecks(Path temp)throws Exception{
        for(int w:List.of(6,7)){
            require(Engine.stylePoints(w,0,10)==0,"zero similarity");
            require(Engine.stylePoints(w,4,10)==w*4/10.0,"partial");
            require(Engine.stylePoints(w,5,10)==w/2.0,"exactly 50%");
            require(Engine.stylePoints(w,50001,100000)==w,"compare before rounding");
            require(Engine.stylePoints(w,4,7)==w,"over 50%");
        }
        Path home=Files.createDirectory(temp.resolve("from-v2"));
        Path projects=home.resolve("projects");
        PracticeFiles.initialize(projects);
        Files.delete(projects.resolve(".course-v3"));
        var old=projects.resolve("P27/Test.java");
        Files.writeString(old,"previous solution");
        var q=Engine.tasks(true).stream().filter(t->t.code().equals("P10")).findFirst().orElseThrow();
        Path unchanged=projects.resolve("P10");
        for(String name:List.of("Test.java","output.dat","output.check"))
            Files.copy(temp.resolve(q.id()).resolve(name),unchanged.resolve(name),StandardCopyOption.REPLACE_EXISTING);
        String stamp=Engine.stamp(unchanged);
        Path progress=Files.writeString(home.resolve("progress.properties"),
            "P36=7.00\nP36.stamp=old\nQ56=0\nQ15=2\nP02=8.00\nP02.stamp="+stamp+"\n");
        Path backup=PracticeFiles.upgrade(home);
        require(Files.readString(backup.resolve("projects/P27/Test.java")).equals("previous solution"),"course backup");
        require(Files.readString(old).contains("inorder")&&Engine.stamp(unchanged).equals(stamp),"new and unchanged projects");
        var state=new Properties();
        try(var in=Files.newInputStream(progress)){state.load(in);}
        require("10.00".equals(state.getProperty("P02"))&&"2".equals(state.getProperty("Q15"))&&
            !state.containsKey("P36")&&!state.containsKey("P36.stamp")&&!state.containsKey("Q56"),"regrade");
        require(PracticeFiles.upgrade(home)==null,"course upgrade once");
        System.out.println("OK: similarity threshold, course migration, backups and regrading");
    }
    static void migrationChecks(Path temp)throws Exception{
        Path home=Files.createDirectory(temp.resolve("migration"));
        Path projects=Files.createDirectory(home.resolve("projects"));
        var bank=Engine.tasks(true);
        require(bank.stream().map(Engine.Task::code).distinct().count()==bank.size(),"project code collision");
        for(var q:bank)PracticeFiles.blank(projects.resolve(q.id()),q.original());
        var linked=bank.stream().filter(t->t.id().equals("P02")).findFirst().orElseThrow();
        var original=linked.original();
        Path from=projects.resolve("P02");
        Files.writeString(from.resolve("Test.java"),original.template().replace("// TODO",original.answer()));
        Files.copy(temp.resolve("P02/output.dat"),from.resolve("output.dat"));
        String oldStamp=Engine.stamp(from);
        Files.writeString(from.resolve("output.check"),oldStamp);
        Files.writeString(projects.resolve("P03/output.dat"),"outdated");
        Files.writeString(projects.resolve("P03/output.check"),"invalid");
        Files.writeString(home.resolve("progress.properties"),"P02=10.00\nP02.stamp="+oldStamp+"\nlast=P03\nlastP=P03\nQ15=2\n");
        Path old=PracticeFiles.upgrade(home);
        require(old!=null&&PracticeFiles.upgrade(home)==null,"upgrade once");
        require(Engine.grade(original,old.resolve("projects/P02")).total()==10 &&
                Engine.grade(linked,projects.resolve("P10")).total()==10,"preserve valid scores");
        require(Files.readString(projects.resolve("P28/output.check")).equals("invalid"),"stale results");
        for(var q:bank){
            Path dir=projects.resolve(q.code());
            require(Files.readString(dir.resolve("Test.java")).contains("Practice "+q.code()+" "),"header "+q.code());
            require(Files.readString(dir.resolve(".vscode/launch.json")).contains("Run "+q.code()+"\""),"launch "+q.code());
        }
        javax.swing.SwingUtilities.invokeAndWait(()->{
            var p=new Practice(home);
            require(p.current.number().equals("P28"),"resume by stable id");
            p.search.setText("P10");
            require(p.active(p.current).total()==10,"saved report");
            p.mode(false);p.search.setText("Q84");
            require(p.current.id().equals("Q15")&&"2".equals(p.state.getProperty(p.current.id())),"choice ownership");
        });
        System.out.println("OK: numbering migration, idempotence, project headers, unchanged grades, stale results");
    }

    static void singleChecks(Path temp)throws Exception{
        for(boolean coding:new boolean[]{true,false}){
            var bank=Engine.tasks(coding);
            Set<String> categories=new HashSet<>(),topics=new HashSet<>();
            String prev="",prevTopic="";
            for(var q:bank){
                if(!q.category().equals(prev))require(categories.add(q.category()),"split category "+q.id());
                if(!q.topic().equals(prevTopic))require(topics.add(q.topic()),"split topic "+q.id());
                prev=q.category();prevTopic=q.topic();
            }
        }
        Path home=Files.createDirectory(temp.resolve("one"));
        var task=Engine.tasks(true).get(0);
        Path dir=Files.createDirectories(home.resolve("projects/P01"));
        for(String f:List.of("Test.java","input.dat","output.dat","output.check"))
            Files.copy(temp.resolve("P01").resolve(f),dir.resolve(f));
        Path other=Files.writeString(Files.createDirectories(home.resolve("projects/P02")).resolve("Test.java"),"other");
        var g=Engine.grade(task,dir);
        Files.writeString(home.resolve("progress.properties"),"P01=10.00\nP01.stamp="+g.stamp()+"\nP02=7.00\nQ01=1\nQ02=2\n");
        javax.swing.SwingUtilities.invokeAndWait(()->{
            try{
                Practice.look();
                var p=new Practice(home);
                p.topics.setSelectedItem("排序算法");
                require(p.visible.size()==9&&p.visible.lastElement().id().equals("P13"),"sorting group");
                p.filter.setSelectedIndex(3);
                p.tab(1);
                require(p.grades.containsKey("P01"),"report before reset");
                Path backup=p.reset(p.current);
                require(p.current.id().equals("P01") && p.page==0 && p.flag(p.current)==0 &&
                        p.grades.isEmpty()&&!p.state.containsKey("P01.stamp"),"reset current program");
                require(Files.readString(dir.resolve("Test.java")).equals(task.template())&&
                        Files.isRegularFile(dir.resolve(".vscode/launch.json"))&&
                        Files.notExists(dir.resolve("output.dat"))&&Files.notExists(dir.resolve("output.check"))&&
                        Engine.grade(task,backup).total()==10,"backup and fresh project");
                p.topics.setSelectedItem("模拟测试");
                require(p.visible.size()==3,"sample filter");
                p.topics.setSelectedItem("全部分类");
                for(String key:List.of("P10","P15","P27")){
                    p.search.setText(key);
                    require(p.visible.size()==1&&p.variants.isVisible()&&p.current.code().equals(key),"first version "+key);
                    ((javax.swing.JButton)p.variants.getComponent(2)).doClick(0);
                    require(p.current.code().equals(key+"-B")&&p.dir(p.current).endsWith(key+"-B"),"second version "+key);
                    require(p.current.template().contains(p.current.name()),"variant banner "+key);
                    ((javax.swing.JButton)p.variants.getComponent(1)).doClick(0);
                    require(p.current.code().equals(key),"return first version "+key);
                }
                p.search.setText("dp");
                require(p.visible.size()==5,"DP search");
                p.search.setText("最大子数组");
                require(p.visible.size()==1&&p.current.number().equals("P42")&&p.variants.isVisible(),"one max item");
                ((javax.swing.JButton)p.variants.getComponent(2)).doClick(0);
                require(p.current.id().equals("P46")&&p.dir(p.current).endsWith("P42-B"),"iteration");
                require(p.current.variant().contains("结尾递推"),"ending-at-i label");
                ((javax.swing.JButton)p.variants.getComponent(3)).doClick(0);
                require(p.current.id().equals("P63")&&p.dir(p.current).endsWith("P42-C")
                        &&p.current.variant().contains("前缀和"),"prefix sum variant");
                p.search.setText("P42-A");
                require(p.current.id().equals("P47")&&p.dir(p.current).endsWith("P42-A"),"divide");
                p.search.setText("");
                require(p.visible.size()==50,"group count");
                for(int i=0;i<p.visible.size();i++)require(p.visible.get(i).number().equals(String.format(Locale.ROOT,"P%02d",i+1)),"program numbering");
                p.topics.setSelectedItem("数据结构");p.mode(false);
                require(p.visible.size()==21,"switch question type with category");
                p.topics.setSelectedItem("全部分类");
                require(p.visible.size()==109,"full choice bank");
                for(int i=0;i<p.visible.size();i++)require(p.visible.get(i).number().equals(String.format(Locale.ROOT,"Q%02d",i+1)),"choice numbering");
                p.search.setText("Q10");
                require(p.visible.size()==1&&p.current.number().equals("Q10"),"exact two-digit lookup");
                p.search.setText("Q109");
                require(p.visible.size()==1&&p.current.number().equals("Q109"),"three-digit lookup");
                p.search.setText("Q01");
                p.tab(1);p.reset(p.current);
                require(p.retry.isVisible()&&p.page==0&&p.flag(p.current)==0,"clear choice");
                p.pick=2;p.reset(p.current);
                require(p.pick==-1,"pending choice");
                var again=new Practice(home);
                require(!again.state.containsKey("P01")&&!again.state.containsKey("Q01")&&
                        "7.00".equals(again.state.getProperty("P02"))&&"2".equals(again.state.getProperty("Q02"))&&
                        Files.readString(other).equals("other"),"single reset persists and preserves neighbors");
            }catch(Exception e){throw new AssertionError(e);}
        });
        Files.createDirectory(home.resolve("blocked"));
        Files.writeString(dir.resolve("Test.java"),"before failure");
        try{
            PracticeFiles.restoreOne(home,task,"blocked",new Properties());
            throw new AssertionError("expected store failure");
        }catch(java.io.IOException expected){}
        require(Files.readString(dir.resolve("Test.java")).equals("before failure"),"rollback");
        System.out.println("OK: grouped bank, search, single reset, backup, isolation, rollback, persistence");
    }
    static void oldPaperChecks(Path temp)throws Exception{
        Path home=Files.createDirectory(temp.resolve("legacy"));
        var session=ExamSession.begin(home);
        var q=session.paper.get(0);
        session.choose(q,2);
        Path record=session.root.resolve(ExamSession.FILE);
        var data=new Properties();
        try(var in=Files.newInputStream(record)){data.load(in);}
        data.setProperty("paper",data.getProperty("paper").replace(session.paper.get(10).id(),"P56"));
        PracticeFiles.store(record,data);
        var saved=Files.writeString(Files.createDirectory(session.root.resolve("projects/P56")).resolve("Test.java"),"old");
        var resumed=ExamSession.history(home).get(0).replaceRetired();
        require(!resumed.paper.contains(ExamSession.RETIRED)&&resumed.paper.stream().map(Engine.Task::id).distinct().count()==18&&
                resumed.answer(resumed.paper.get(0))==2&&resumed.start==session.start&&
                Files.readString(saved).equals("old")&&resumed.status(resumed.paper.get(10)).equals("未答"),"old exam resume");
        data.remove("layout");
        data.setProperty("end",Long.toString(session.start+1000));data.setProperty("total","71.00");
        PracticeFiles.store(record,data);
        var old=ExamSession.history(home).get(0).replaceRetired();
        require(old.paper.contains(ExamSession.RETIRED)&&old.total().equals("71.00")&&
                old.paper.stream().allMatch(t->t.code().equals(t.id())),"old report");
        javax.swing.SwingUtilities.invokeAndWait(()->new ExamPanel(old).select(10));
    }

    static void scoringChecks(Path temp)throws Exception{
        Path home=Files.createDirectory(temp.resolve("scoring"));
        var exam=ExamSession.begin(home);
        var program=exam.paper.get(10);
        var bank=Engine.tasks(true);
        for(String code:List.of("P01","P10",program.code())){
            var q=bank.stream().filter(t->t.code().equals(code)).findFirst().orElseThrow();
            Path d=q.code().equals(program.code())?exam.dir(program):Files.createDirectory(home.resolve(code));
            for(String name:List.of("Test.java","input.dat"))
                Files.copy(temp.resolve(q.id()).resolve(name),d.resolve(name),StandardCopyOption.REPLACE_EXISTING);
            int n=q.expected().size();
            for(int failures:List.of(0,n/2,n,1)){
                var lines=new ArrayList<>(q.expected());
                for(int i=n-failures;i<n;i++)lines.set(i,lines.get(i)+"!");
                Files.write(d.resolve("output.dat"),lines);
                Files.writeString(d.resolve("output.check"),Engine.stamp(d));
                var g=Engine.grade(q,d);
                require(g.passed()==n-failures&&g.result()==(failures==0?10-q.weight():0)
                        &&g.style()==q.weight()&&g.total()==(failures==0?10:q.weight()),"result points "+q.code()+" "+failures);
            }
        }
        exam.submit(exam.start+1000);
        require(exam.total().equals(Ui.num(program.weight()))&&exam.breakdown(program).contains("0.00 / "+(10-program.weight()))
                &&exam.report(program).contains(Practice.RESULT_RULE),"exam retains only similarity points");
        System.out.println("OK: all-or-nothing result points, independent similarity, practice and exam");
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
            require(draw.subList(0,10).stream().filter(ExamSession::sortingProperty).count()>=5,"sorting quota");
            var counts=new HashMap<String,Integer>();
            for(var q:draw.subList(10,18))counts.merge(q.category(),1,Integer::sum);
            require(counts.size()==5&&Collections.max(counts.values())==2,"balanced programs");
            require(draw.stream().map(Engine.Task::number).distinct().count()==18 && draw.size()==18,"duplicate question");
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
        var first=exam.paper.get(0);
        var program=exam.paper.get(10);
        exam.reset(first);
        Path backup=exam.reset(program);
        var savedExam=ExamSession.history(home).get(0);
        require(savedExam.answer(savedExam.paper.get(0))==-1 &&
                savedExam.status(savedExam.paper.get(10)).equals("未答") &&
                Engine.grade(program,backup).total()==10 &&
                savedExam.start==exam.start && Files.readString(saved).equals("practice work"),"exam single reset");
        exam.choose(first,first.correct());
        referenceRun(temp,exam,program);
        var resumed=ExamSession.history(home).get(0);
        require(!resumed.finished()&&resumed.start==exam.start&&resumed.paper.toString().equals(exam.paper.toString()),"resume");
        resumed.submit(exam.start+7262000);
        require(resumed.total().equals("100.00")&&resumed.subtotal(false).equals("20")&&resumed.subtotal(true).equals("80.00"),"100 points");
        var code=resumed.paper.get(10);
        Files.writeString(resumed.dir(code).resolve("Test.java"),"edited after submission");
        resumed.submit(exam.start+8200000);
        var frozen=ExamSession.history(home).get(0);
        require(frozen.report(code).contains("超过 50%"),"exam scoring rule");
        require(frozen.elapsed(0).equals("02:01:02")&&frozen.total().equals("100.00")&&frozen.report(code).contains(code.answer()),"frozen report");
        try{
            frozen.choose(frozen.paper.get(0),1);
            throw new AssertionError("editing submitted exam");
        }catch(IllegalStateException expected){}
        try{
            frozen.reset(frozen.paper.get(10));
            throw new AssertionError("reset submitted exam");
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
            Path dir=home.resolve("projects").resolve(q.code());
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
        require(choices.stream().filter(ExamSession::sortingProperty).count()==32,"sorting properties");
        for(var old:Engine.archivedChoices())require(ids.add(old.id()),"archive ID");
        for (var q : choices) {
            if (!ids.add(q.id()) || q.data().length!=11 || q.correct()<0 || q.correct()>3 ||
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
        var stream=programs.stream().filter(q->q.code().equals("P19")).findFirst().orElseThrow();
        var sf=Engine.features(stream,stream.answer());
        require(sf.getOrDefault("maintain · CALL maxHeapify",0)==1&&stream.data()[5].equals("maintain")&&!stream.answer().contains("void maxHeapify"),"single stream update");
        require(stream.cases().size()==64&&stream.expected().get(0).equals("[-1, 0, 1]"),"smallest k");
        var queues=Engine.groups(programs).get("P15");
        var marked=queues.get(0);
        var spare=queues.get(1);
        require(marked.cases().size()==64&&marked.cases().equals(spare.cases()),"same queue inputs");
        require(marked.template().contains("head = -1")&&spare.template().contains("new double[size + 1]"),"queue layouts");
        Path previous=Files.createDirectory(temp.resolve("queue-upgrade"));
        Path existing=Files.createDirectories(previous.resolve("projects/P15"));
        for(String name:List.of("Test.java","input.dat","output.dat","output.check"))
            Files.copy(temp.resolve(marked.id()).resolve(name),existing.resolve(name));
        String stamp=Engine.stamp(existing);
        TemplateUpdate.refresh(previous,programs);
        Path added=previous.resolve("projects/P15-B/Test.java");
        require(Files.readString(added).equals(spare.template())&&stamp.equals(Engine.stamp(existing))
                &&Engine.grade(marked,existing).total()==10,"queue upgrade preserves the original");
        Files.writeString(added,spare.template().replace("// TODO",spare.answer()));
        TemplateUpdate.refresh(previous,programs);
        require(Engine.extract(Files.readString(added)).equals(spare.answer()),"keep spare-slot attempt");
        var graph=programs.stream().filter(q->q.code().equals("P44")).findFirst().orElseThrow();
        Path graphFile=previous.resolve("projects/P44/Test.java");
        require(Files.readString(graphFile).equals(graph.template())&&graph.cases().size()==64,"new graph on upgrade");
        Files.writeString(graphFile,graph.template().replace("// TODO",graph.answer()));
        TemplateUpdate.refresh(previous,programs);
        require(Engine.extract(Files.readString(graphFile)).equals(graph.answer()),"preserve graph attempt");
        require(new JavaAssist(graph).headers.get("buildGraph").equals(
                "Map<Vertex, ArrayList<Vertex>> buildGraph(Vertex[] V, Edge[] edges)"),"graph completion");
        require(graph.expected().get(0).equals("{A=[C, B], B=[A], C=[], D=[]}"),"graph example");
        require(new JavaAssist(graph).headers.containsKey("Vertex")&&graph.classAndMethod(),"graph class completion");
        var gf=Engine.features(graph,graph.answer());
        require(gf.containsKey("Vertex · IMPLEMENTS Comparable<Vertex>")&&gf.containsKey("Vertex · FIELD String")
                &&gf.containsKey("Vertex.compareTo · CALL compareTo")&&gf.containsKey("Vertex.toString · RETURN IDENTIFIER")
                &&gf.containsKey("buildGraph · CALL put")&&gf.containsKey("buildGraph · CALL add"),"score graph class and builder");
        try{
            Engine.features(graph,graph.answer().substring(graph.answer().indexOf("Map<Vertex, ArrayList")));
            throw new AssertionError("missing Vertex accepted");
        }catch(java.io.IOException ex){require(ex.getMessage().contains("Vertex"),"missing class diagnostic");}
        var maxGroup=Engine.groups(programs).get("P42");
        require(maxGroup.stream().map(Engine.Task::code).toList().equals(List.of("P42-A","P42-B","P42-C")),"max subarray group");
        var ending=maxGroup.get(1);
        var prefixSum=maxGroup.get(2);
        require(ending.cases().equals(prefixSum.cases())&&ending.expected().equals(prefixSum.expected()),"same iteration inputs and results");
        require(!ending.answer().contains("minSum")&&prefixSum.answer().contains("minSum")
                &&new JavaAssist(ending).headers.equals(new JavaAssist(prefixSum).headers),"different states, same signature");
        Path prefixFile=previous.resolve("projects/P42-C/Test.java");
        require(Files.readString(prefixFile).equals(prefixSum.template()),"add prefix project on upgrade");
        Files.writeString(prefixFile,prefixSum.template().replace("// TODO",prefixSum.answer()));
        TemplateUpdate.refresh(previous,programs);
        require(Engine.extract(Files.readString(prefixFile)).equals(prefixSum.answer()),"keep prefix attempt");
        var sorts=Engine.groups(programs).get("P06");
        require(sorts.size()==2&&sorts.get(0).code().equals("P06")&&sorts.get(1).code().equals("P06-B")
                &&sorts.get(0).variant().equals("1-based")&&sorts.get(1).variant().equals("0-based"),"heap sort variants");
        require(sorts.get(0).cases().equals(sorts.get(1).cases())&&sorts.get(0).expected().equals(sorts.get(1).expected()),"heap sort cases");
        Path original=Files.createDirectories(previous.resolve("projects/P06"));
        for(String name:List.of("Test.java","input.dat","output.dat","output.check"))
            Files.copy(temp.resolve(sorts.get(0).id()).resolve(name),original.resolve(name));
        String originalStamp=Engine.stamp(original);
        Path second=previous.resolve("projects/P06-B/Test.java");
        require(Files.readString(second).equals(sorts.get(1).template()),"new zero-based project");
        Files.writeString(second,sorts.get(1).template().replace("// TODO",sorts.get(1).answer()));
        TemplateUpdate.refresh(previous,programs);
        require(originalStamp.equals(Engine.stamp(original))&&Engine.grade(sorts.get(0),original).total()==10
                &&Engine.extract(Files.readString(second)).equals(sorts.get(1).answer()),"heap sort projects preserved");
        var heaps=Engine.groups(programs).get("P18");
        require(heaps.size()==2&&heaps.get(0).code().equals("P18-A")&&heaps.get(1).code().equals("P18-B"),"heap variants");
        require(heaps.get(0).expected().equals(heaps.get(1).expected()),"same heap results");
        var radix=programs.stream().filter(q->q.code().equals("P08")).findFirst().orElseThrow();
        var methods=new JavaAssist(radix).headers;
        require("void radixSort(int a[])".equals(methods.get("radixSort"))&&
                "int[] countingSort(int a[], int idx)".equals(methods.get("countingSort"))&&
                "int numberdigit(int a, int n)".equals(methods.get("numberdigit")),"P08 completion");
        require(radix.cases().size()==136&&radix.cases().stream().filter(c->c.startsWith("digit ")).count()==32&&
                radix.cases().stream().filter(c->c.startsWith("get ")).count()==40,"single digit");
        for(int i=0;i<10;i++){
            int position=radix.cases().indexOf("get 2147483647 "+i);
            require(position>=0&&radix.expected().get(position).equals("7463847412".substring(i,i+1)),"digit "+i);
        }
        require(!radix.answer().contains("log10")&&radix.answer().contains("k /= 10"),"integer digit count");
        var rf=Engine.features(radix,radix.answer());
        require(rf.containsKey("radixSort · CALL countingSort")&&rf.containsKey("countingSort · CALL numberdigit"),"P08 features");
        for(String key:List.of("P10","P15","P27")){
            var group=Engine.groups(programs).get(key);
            require(group.size()==2&&group.stream().allMatch(t->!t.variant().isBlank()),"variant labels "+key);
            require(group.get(0).expected().equals(group.get(1).expected()),"consistent variants "+key);
        }
        for(var q:programs){
            if(q.category().equals("递归与基础算法"))
                require(!q.answer().contains("?")&&!q.template().contains("?"),"plain branches "+q.code());
            if(q.category().equals("图论"))
                require(!q.answer().contains("init(")&&!q.template().contains("init("),"inline initialization");
            var features157=Engine.features(q,q.answer());
            if(q.code().equals("P10-B"))require(features157.containsKey("searchHelper · CALL searchHelper"),"recursive lookup");
            if(q.category().equals("图论")){
                require(q.template().contains("class Vertex ")&&!q.template().contains("Vertexx")
                        &&!q.answer().contains("Vertexx"),"standard vertex type "+q.code());
            }
            if(q.code().equals("P46-A")){
                require(q.variant().equals("栈实现DFS")&&q.template().contains(q.name()),"HW11 variant name");
                require(!q.answer().contains(".d =")&&!q.answer().contains(".pi")
                        &&!q.template().contains("d = Integer.MAX_VALUE")&&!q.template().contains("pi =")
                        &&features157.getOrDefault("DFS · IF EQUAL_TO",0)==1
                        &&features157.getOrDefault("DFS · CALL push",0)==2
                        &&q.answer().indexOf("stk.pop()")<q.answer().indexOf("if (u.col == Color.WHITE)")
                        &&q.answer().contains("for (Vertex v : G.get(u))\n                stk.push(v);"),
                        "HW11 mark on first pop and push all neighbors");
            }
            if(q.code().equals("P47")){
                var headers=new JavaAssist(q).headers;
                require("void topologicalSort(Map<Vertex, ArrayList<Vertex>> G)".equals(headers.get("topologicalSort"))
                        &&headers.containsKey("Dfs"),"P47 completion for both methods");
                var frame=q.template();
                require(!frame.substring(frame.indexOf("class Exam"),frame.indexOf("class Vertex")).contains("void ")
                        &&frame.contains("e.topologicalSort(G)"),"P47 blank exam and driver");
                require(features157.containsKey("Dfs · CALL Dfs")&&features157.containsKey("Dfs · CALL push")
                        &&features157.containsKey("topologicalSort · CALL Dfs")
                        &&features157.containsKey("topologicalSort · CALL System.out.println"),"P47 grade both methods");
                int split=q.answer().indexOf("void topologicalSort");
                for(String missing:List.of("Dfs","topologicalSort")){
                    String single=missing.equals("Dfs")?q.answer().substring(split):q.answer().substring(0,split);
                    try{Engine.features(q,single);throw new AssertionError("P47 missing "+missing);}
                    catch(java.io.IOException e){require(e.getMessage().contains(missing),"P47 missing method diagnostic");}
                }
            }
            if(q.code().equals("P30")){
                require("int productOdd(int a)".equals(new JavaAssist(q).headers.get("productOdd"))
                        &&q.template().contains("e.productOdd(a)")&&!q.template().contains("line.chars()")
                        &&features157.containsKey("productOdd · CALL productOdd"),"P30 integer recursion");
            }
            if(q.code().equals("P27")){
                require("boolean checkHelper(TreeNode pre, TreeNode x)".equals(new JavaAssist(q).headers.get("checkHelper")),
                        "P27 TreeNode completion");
                require(features157.containsKey("checkHelper · WRITE MEMBER_SELECT")&&!q.answer().contains("pre["),
                        "P27 shared previous key");
            }
            if(q.code().equals("P27-B"))require(features157.containsKey("isBST · CALL Tree_Maximum")&&features157.containsKey("isBST · CALL Tree_Minimum"),"ordinary BST");
            if(q.code().equals("P42-A"))require(features157.containsKey("MaximumCrossingSubarray · READ")&&q.cases().size()==100,"cross method");
            if(q.code().equals("P24")||q.code().equals("P25")){
                boolean successor=q.code().equals("P24");
                String main=successor?"Successor":"Predecessor";
                String helper=successor?"Tree_Minimum":"Tree_Maximum";
                String prefix=successor?"min ":"max ";
                require(q.cases().size()==96&&q.cases().stream().filter(x->x.startsWith(prefix)).count()==32,
                        "independent subtree cases "+q.code());
                require(!q.template().substring(q.template().indexOf("class Exam"),q.template().indexOf("class TreeNode")).contains("Tree_"),
                        "no supplied subtree helpers "+q.code());
                require(features157.containsKey(main+" · CALL "+helper)&&features157.containsKey(helper+" · CALL "+helper),
                        "grade recursive helper "+q.code());
                require(new JavaAssist(q).headers.get(helper).equals("TreeNode "+helper+"(TreeNode x)"),"subtree completion");
                try{
                    Engine.features(q,q.answer().substring(0,q.answer().indexOf("TreeNode "+helper)));
                    throw new AssertionError("missing subtree helper accepted");
                }catch(java.io.IOException expected){require(expected.getMessage().contains(helper),"missing subtree helper message");}
            }
            if(q.code().equals("P22"))require(q.expected().get(q.cases().indexOf("3 3 3")).equals("3 3 3 # # # #"),"duplicates left");
        }
        require(count==4049&&programs.size()==60,"expanded cases");
        var merge=programs.stream().filter(q->q.code().equals("P04")).findFirst().orElseThrow();
        var features=Engine.features(merge,merge.answer());
        require(features.containsKey("mergeSort · CALL merge")&&features.containsKey("merge · READ"),"grade both merge procedures");
        require(merge.cases().stream().filter(c->c.startsWith("merge ")).count()>=2,"independent merge cases");
        try{
            Engine.features(merge,merge.answer().split("static void merge\\(")[0]);
            throw new AssertionError("missing merge");
        }catch(java.io.IOException expected){require(expected.getMessage().contains("merge"),"missing method message");}
        var hints=new JavaAssist(merge);
        require(hints.headers.get("mergeSort").equals("static void mergeSort(int[] a, int p, int r)")&&
                hints.headers.get("merge").equals("static void merge(int[] a, int p, int q, int r)"),"course parameter names");
        require(TemplateUpdate.refresh(temp,programs)==null,"absent project root");
        System.out.println("OK: mergeSort and merge grading, calls, standalone cases and signatures");
        editorChecks(temp.toAbsolutePath());
        EditorChecks.verify(temp);
        require(!ids.contains("P55")&&!ids.contains("P56")&&!ids.contains("P48"),"removed tasks");
        migrationChecks(temp);
        courseChecks(temp);
        singleChecks(temp);
        LanguageChecks.verify(temp);
        oldPaperChecks(temp);
        scoringChecks(temp);
        ExamScopeChecks.verify(temp);
        examChecks(temp);
        try (var files=Files.walk(temp)) {
            for (Path p:files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
