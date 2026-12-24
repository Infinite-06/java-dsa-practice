import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.net.URI;
import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;

// Offline exercise grader. Parser only: submitted source is never executed by this application.
final class Engine {
    static String resource(String name) {
        try (InputStream in=Engine.class.getResourceAsStream("/assets/"+name)) {
            if(in==null)throw new IOException("Missing resource "+name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n","\n");
        } catch(IOException e){throw new UncheckedIOException(e);}
    }
    // id is the permanent key of a solution and of its saved grades.
    // number is the row in the current bank, code also identifies the solution project.
    record Task(String[] data,boolean legacy) {
        Task(String[] data){this(data,false);}
        String code(){return legacy||data.length<4?id():data[data.length-1];}
        String number(){return program()?code().substring(0,3):code();}
        boolean hasVariant(){return program()&&!legacy&&!retired()&&name().contains(" · ");}
        String title(){return !hasVariant()?name():name().split(" · ",2)[0];}
        String variant(){return !hasVariant()?"":name().split(" · ",2)[1];}
        boolean retired(){return data.length==3;}
        Task original(){return new Task(data,true);}
        String id(){return data[0];}
        String topic(){return data[1];}
        String category(){
            int i=topic().indexOf(" · ");
            return i<0?topic():topic().substring(0,i);
        }
        boolean classAndMethod(){return program()&&!retired()&&data[6].equals("class+method");}
        boolean sample(){return id().equals("P01")||id().equals("P02")||id().equals("P03");}
        String name(){return data[2];}
        boolean program(){return id().startsWith("P");}
        int correct(){return Integer.parseInt(data[8]);}
        String explanation(){return program()?data[4]:data[9];}
        String get(String file){return resource(id()+"/"+file);}
        String template(){return renumber(get("Test.java"));}
        String renumber(String source){
            if(code().equals(id()))return source;
            // Only edit the generated banner and runner, never the submitted methods.
            int marker=source.indexOf("class Exam");
            int runner=source.lastIndexOf("public class Test");
            if(marker<0||runner<marker)throw new IllegalArgumentException("缺少项目框架 "+id());
            String header=source.substring(0,marker).replace("Practice "+id()+" ","Practice "+code()+" ");
            String driver=source.substring(runner).replace("Practice "+id()+" ","Practice "+code()+" ")
                .replace("projects/"+id()+"\"", "projects/"+code()+"\"")
                .replace("Open the "+id()+" folder","Open the "+code()+" folder");
            return header+source.substring(marker,runner)+driver;
        }
        String answer(){return get("answer.txt").strip();}
        List<String> cases(){return get("input.dat").lines().toList();}
        List<String> expected(){return get("expected.dat").lines().toList();}
        int weight(){return id().equals("P02")?7:6;}
        public String toString(){return code()+"   "+name();}
    }
    // Stable ids, not the displayed numbers. Only these projects need new templates.
    private static final Set<String> REVISED=Set.of(
        "P09","P26","P27","P24","P28","P25","P29","P08","P10","P36","P44",
        "P45","P47","P46","P49","P50","P38","P51","P39","P42","P43");
    // These IDs are only resolved when opening a previously saved paper.
    static List<Task> archivedChoices(){
        return resource("archive-choices.tsv").lines().map(s->new Task(s.split("\t",-1))).toList();
    }
    static List<Task> oldChoices(){
        return resource("old-choices-v2.tsv").lines().map(s->new Task(s.split("\t",-1))).toList();
    }
    static boolean revised(Task q){
        return REVISED.contains(q.id());
    }
    static List<Task> tasks(boolean program) {
        return resource(program?"programs.tsv":"choices.tsv").lines().filter(s->!s.isBlank())
            .map(s->new Task(s.split("\t",-1))).toList();
    }
    static Map<String,List<Task>> groups(List<Task> tasks){
        var result=new LinkedHashMap<String,List<Task>>();
        for(var q:tasks)result.computeIfAbsent(q.number(),k->new ArrayList<>()).add(q);
        return result;
    }
    static final String BEGIN="/**********Begin**********/",END="/********** End **********/";
    // VS Code can insert spaces on either side of Begin and End when formatting.
    static String markers(String code){
        return code.replaceAll("/\\*{10}\\h*Begin\\h*\\*{10}/",BEGIN)
                   .replaceAll("/\\*{10}\\h*End\\h*\\*{10}/",END);
    }
    static String extract(String code) {
        code=markers(code);
        int a=code.indexOf(BEGIN),b=code.indexOf(END);
        if(a<0||b<a+BEGIN.length()||a!=code.lastIndexOf(BEGIN)||b!=code.lastIndexOf(END))
            throw new IllegalArgumentException("请保留一对原始 Begin 和 End 注释。可在试题要求页对照。");
        return code.substring(a+BEGIN.length(),b).stripIndent().strip();
    }
    static String outer(String code) {
        code=markers(code);
        return (code.substring(0,code.indexOf(BEGIN))+code.substring(code.indexOf(END))).replaceAll("(?m)^\\s*import\\s+[^;]+;","").replaceAll("\\s+","");
    }
    static String hash(Path path) throws Exception {
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    }
    static String stamp(Path dir) throws Exception {
        return hash(dir.resolve("Test.java"))+" "+hash(dir.resolve("input.dat"))+" "+hash(dir.resolve("output.dat"));
    }
    static String verify(Task task,Path dir) throws Exception {
        Path src=dir.resolve("Test.java"),in=dir.resolve("input.dat");
        if(!Files.exists(src)||!Files.exists(in))throw new IOException("缺少 Test.java 或 input.dat。请检查本题目录。");
        if(!task.cases().equals(Files.readAllLines(in)))throw new IOException("input.dat 与本题测试集不一致，请恢复原测试数据。");
        String code=Files.readString(src);
        String snippet=extract(code);
        if(snippet.isBlank() || snippet.equals("// TODO"))throw new IOException("尚未作答。请在 VS Code 中补全 Begin 与 End 之间的代码。");
        if(!Files.isRegularFile(dir.resolve("output.dat"))||!Files.isRegularFile(dir.resolve("output.check")))
            throw new IOException("没有完整的测试结果。请保存文件并运行 Test.main，等待控制台显示示例结果。");
        if(!stamp(dir).equals(Files.readString(dir.resolve("output.check")).strip()))
            throw new IOException("结果已过期。代码、测试数据或输出有变化，请保存并重新运行 Test.main。");
        return code;
    }
    // Reference feature coverage on the requested method bodies.
    static class Features extends TreeScanner<Void,Void> {
        final Map<String,Integer> counts=new LinkedHashMap<>();
        boolean step;
        String prefix="";
        void add(String k){counts.merge(prefix+k,1,Integer::sum);}
        ExpressionTree strip(ExpressionTree x){while(x instanceof ParenthesizedTree p)x=p.getExpression();return x;}
        public Void visitMemberSelect(MemberSelectTree m,Void p){
            add("FIELD."+m.getIdentifier());return super.visitMemberSelect(m,p);
        }
        public Void visitMethodInvocation(MethodInvocationTree m,Void p){
            var fn=m.getMethodSelect();
            if(fn instanceof MemberSelectTree s){
                String owner=s.getExpression().toString();
                add("CALL "+(Set.of("Math","Arrays","Integer","System.out","Collections").contains(owner)?owner+".":"")+s.getIdentifier());
                scan(s.getExpression(),p);
            }else add("CALL "+fn);
            scan(m.getArguments(),p);return null;
        }
        public Void visitArrayAccess(ArrayAccessTree m,Void p){add("READ");return super.visitArrayAccess(m,p);}
        public Void visitAssignment(AssignmentTree m,Void p){
            var lhs=strip(m.getVariable());
            add((step?"STEP_WRITE ":"WRITE ")+lhs.getKind());
            if(lhs instanceof ArrayAccessTree a){scan(a.getExpression(),p);scan(a.getIndex(),p);}
            else if(lhs instanceof MemberSelectTree s)scan(s.getExpression(),p);
            scan(m.getExpression(),p);return null;
        }
        public Void visitReturn(ReturnTree m,Void p){
            add("RETURN "+(m.getExpression()==null?"VOID":strip(m.getExpression()).getKind()));
            return super.visitReturn(m,p);
        }
        public Void visitIf(IfTree m,Void p){add("IF "+strip(m.getCondition()).getKind());return super.visitIf(m,p);}
        public Void visitWhileLoop(WhileLoopTree m,Void p){add("WHILE");return super.visitWhileLoop(m,p);}
        public Void visitForLoop(ForLoopTree m,Void p){
            scan(m.getInitializer(),p);scan(m.getCondition(),p);
            boolean old=step;step=true;scan(m.getUpdate(),p);step=old;scan(m.getStatement(),p);
            return null;
        }
    }
    static Map<String,Integer> features(Task task,String snippet) throws Exception {
        var compiler=ToolProvider.getSystemJavaCompiler();
        if(compiler==null)throw new IOException("评分需要完整 JDK 17 或更高版本。");
        String unit="class Exam {\n"+(task.data[6].equals("body")?"CNode Search(CNode nil,int x){\n"+snippet+"\n}":snippet)+"\n}";
        JavaFileObject file=new SimpleJavaFileObject(URI.create("string:///Exam.java"),JavaFileObject.Kind.SOURCE){
            public CharSequence getCharContent(boolean ignore){return unit;}
        };
        DiagnosticCollector<JavaFileObject> errors=new DiagnosticCollector<>();
        try(var files=compiler.getStandardFileManager(errors,null,null)){
            var jt=(JavacTask)compiler.getTask(null,files,errors,List.of("-proc:none"),null,List.of(file));
            var tree=jt.parse().iterator().next();
            for(var d:errors.getDiagnostics())if(d.getKind()==Diagnostic.Kind.ERROR)
                throw new IOException("补全区的 Java 语法错误，"+d.getMessage(null));
            var cls=(ClassTree)tree.getTypeDecls().get(0);
            var visitor=new Features();
            var targets=new LinkedHashSet<>(Arrays.asList(task.data[5].split(",")));
            for(Tree t:cls.getMembers())if(t instanceof MethodTree m && m.getBody()!=null && targets.remove(m.getName().toString())){
                visitor.prefix=m.getName()+" · ";
                visitor.scan(m.getBody(),null);
            }
            if(task.classAndMethod()){
                for(Tree t:cls.getMembers())if(t instanceof ClassTree inner && targets.remove(inner.getSimpleName().toString())){
                    String type=inner.getSimpleName().toString();
                    visitor.prefix=type+" · ";
                    for(Tree base:inner.getImplementsClause())visitor.add("IMPLEMENTS "+base);
                    for(Tree member:inner.getMembers()){
                        if(member instanceof VariableTree field)visitor.add("FIELD "+field.getType());
                        if(member instanceof MethodTree method && method.getBody()!=null){
                            String name=method.getReturnType()==null?type:method.getName().toString();
                            visitor.prefix=type+"."+name+" · ";
                            visitor.scan(method.getBody(),null);
                            visitor.prefix=type+" · ";
                        }
                    }
                }
            }
            if(!targets.isEmpty())throw new IOException((task.classAndMethod()?"尚缺要求的类或方法 ":"尚缺要求的方法 ")+targets+"，请在补全区实现后重新运行。");
            return visitor.counts;
        }
    }
    // Compare the integer counts before rounding the displayed percentage.
    static double stylePoints(int weight,int hits,int count) {
        return 2L*hits > count ? weight : weight*(double)hits/count;
    }
    record Grade(int hits,int count,int passed,List<String> got,List<String> details,
                 double result,double style,String snippet,String stamp) {
        double sim(){return hits*100.0/count;}
        double total(){return result+style;}
    }
    static Grade grade(Task task,Path dir) throws Exception {
        String code=verify(task,dir),snippet=extract(code);
        String stamp=Files.readString(dir.resolve("output.check")).strip();
        if(!outer(code).equals(outer(task.template())))throw new IOException("补全区以外的框架已变化，请对照试题要求恢复。只允许修改 Begin、End 之间的代码。");
        var ref=features(task,task.answer());
        var sol=features(task,snippet);
        int hits=0,count=0,passed=0;
        List<String> details=new ArrayList<>();
        for(var item:ref.entrySet()){
            int n=item.getValue(),k=Math.min(n,sol.getOrDefault(item.getKey(),0));
            hits+=k;count+=n;
            details.add((k==n?"  ":"- ")+k+" / "+n+"    "+item.getKey());
        }
        if(count==0)throw new IOException("参考特征为空，无法评分。");
        var exp=task.expected();
        var got=Files.readAllLines(dir.resolve("output.dat"));
        if(got.size()!=exp.size())throw new IOException("输出行数异常，请用原框架重新运行。");
        for(int i=0;i<exp.size();i++)if(exp.get(i).equals(got.get(i)))passed++;
        if(!stamp.equals(stamp(dir)))throw new IOException("评分期间文件发生变化，请重新运行。");
        return new Grade(hits,count,passed,got,details,passed==exp.size() ? 10-task.weight() : 0,
                stylePoints(task.weight(),hits,count),snippet,stamp);
    }
}
