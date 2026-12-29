import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** A paper, its isolated Java projects, and a permanent report after submission. */
final class ExamSession {
    static final int CHOICES=10, PROGRAMS=8, CHOICE_POINTS=2;
    // Only used while reading older reports. Never part of either question bank.
    static final Engine.Task RETIRED=new Engine.Task(new String[]{"P56","历史试卷","已移除的试题"});
    static final Engine.Task OLD_MAX=new Engine.Task(new String[]{"P48","历史试卷","最大子数组 · 旧版"});
    static final String FILE="exam.properties";
    final Path root;
    final List<Engine.Task> paper;
    final long start;
    private Properties data;

    private ExamSession(Path root, List<Engine.Task> paper, Properties data) {
        this.root=root;
        this.paper=List.copyOf(paper);
        this.data=data;
        start=Long.parseLong(data.getProperty("start"));
    }

    static final int MIN_SORTING = 5;
    static boolean sortingProperty(Engine.Task task){
        return !task.program() && task.category().equals("排序性质专项");
    }

    static List<Engine.Task> draw() throws IOException {return draw(new ExamScope());}

    static List<Engine.Task> draw(ExamScope scope)throws IOException{
        String problem=scope.problem();
        if(!problem.isEmpty())throw new IOException("请调整抽题范围。"+problem);
        var choices=new ArrayList<>(scope.choices.stream().filter(scope::selected).toList());
        var focus=new ArrayList<>(choices.stream().filter(ExamSession::sortingProperty).toList());
        Collections.shuffle(focus);
        var paper=new ArrayList<>(focus.subList(0,Math.min(MIN_SORTING,focus.size())));
        choices.removeAll(paper);
        Collections.shuffle(choices);
        paper.addAll(choices.subList(0,CHOICES-paper.size()));
        Collections.shuffle(paper);

        // One number per round per nonempty category. Pick the variant only after the number.
        var sections=new LinkedHashMap<String,List<List<Engine.Task>>>();
        for(var group:Engine.groups(scope.programs.stream().filter(scope::selected).toList()).values())
            sections.computeIfAbsent(group.get(0).category(),k->new ArrayList<>()).add(group);
        var pools=new ArrayList<>(sections.values());
        pools.forEach(Collections::shuffle);
        var programs=new ArrayList<Engine.Task>();
        var random=new Random();
        while(programs.size()<PROGRAMS){
            Collections.shuffle(pools);
            for(var pool:pools){
                if(pool.isEmpty())continue;
                var group=pool.remove(pool.size()-1);
                programs.add(group.get(random.nextInt(group.size())));
                if(programs.size()==PROGRAMS)break;
            }
        }
        Collections.shuffle(programs);
        paper.addAll(programs);
        return paper;
    }

    static ExamSession begin(Path home) throws IOException {
        var paper=draw(ExamScope.load(home));
        Path dir=Files.createDirectories(home.resolve("exams"));
        Path pending=Files.createTempDirectory(dir,".preparing-");
        try {
            for (var q:paper) if(q.program()) PracticeFiles.blank(pending.resolve("projects").resolve(q.code()),q);
            var p=new Properties();
            var ids=new StringJoiner(",");
            for(var q:paper) ids.add(q.id());
            p.setProperty("paper",ids.toString());
            p.setProperty("layout","2");
            p.setProperty("course","3");
            long start=System.currentTimeMillis();
            p.setProperty("start",Long.toString(start));
            PracticeFiles.store(pending.resolve(FILE),p);
            Path root=Files.move(pending,dir.resolve("exam-"+start));
            return new ExamSession(root,paper,p);
        } finally {
            if(Files.exists(pending)) PracticeFiles.discard(pending);
        }
    }

    static List<ExamSession> history(Path home) throws IOException {
        var result=new ArrayList<ExamSession>();
        Path dir=home.resolve("exams");
        if (Files.notExists(dir)) return result;
        var bank=new HashMap<String,Engine.Task>();
        for(boolean coding:new boolean[]{false,true})
            for(var q:Engine.tasks(coding)) bank.put(q.id(),q);
        for(var q:Engine.archivedChoices())bank.put(q.id(),q);
        bank.put("P55",new Engine.Task(new String[]{"P55","历史试卷","P44 · 已移除的试题"}));
        bank.put(RETIRED.id(),RETIRED);
        bank.put(OLD_MAX.id(),OLD_MAX);
        var previous=new HashMap<>(bank);
        for(var q:Engine.oldChoices())previous.put(q.id(),q);
        for(var q:bank.values())if(Engine.revised(q))
            previous.put(q.id(),new Engine.Task(new String[]{q.id(),"历史试卷",q.code()+" · 改版前试题"}));
        try(var dirs=Files.newDirectoryStream(dir,"exam-*")){
            for(Path root:dirs){
                var p=new Properties();
                try(var in=Files.newInputStream(root.resolve(FILE))){p.load(in);}
                var ids=Arrays.asList(p.getProperty("paper","").split(","));
                boolean legacy=!"2".equals(p.getProperty("layout"));
                boolean course="3".equals(p.getProperty("course"));
                var paper=ids.stream().map(id->(course||p.containsKey("updated."+id)?bank:previous).get(id))
                    .map(q->legacy&&q!=null&&!q.retired()?q.original():q).toList();
                if(paper.size()!=CHOICES+PROGRAMS || new HashSet<>(ids).size()!=paper.size())
                    throw new IOException("试卷不完整\n"+root);
                for(int i=0;i<paper.size();i++)
                    if(paper.get(i)==null || paper.get(i).program()!=(i>=CHOICES))
                        throw new IOException("试题与当前题库不匹配\n"+root);
                int graph=ids.indexOf("P61");
                if(graph>=0 && TemplateUpdate.weightedGraph(root.resolve("projects")
                        .resolve(paper.get(graph).code()).resolve("Test.java"))){
                    paper=new ArrayList<>(paper);
                    paper.set(graph,new Engine.Task(new String[]{"P61","历史试卷","P44 · 旧版建图"}));
                }
                result.add(new ExamSession(root,paper,p));
            }
        }
        result.sort(Comparator.comparingLong((ExamSession s)->s.start).reversed());
        return result;
    }

    int retiredIndex(){
        for(int i=0;i<paper.size();i++)if(paper.get(i).retired())return i;
        return -1;
    }
    ExamSession replaceRetired()throws IOException{
        int i=retiredIndex();
        if(finished()||i<0)return this;
        var unused=new ArrayList<>(Engine.tasks(true));
        if(!"2".equals(data.getProperty("layout")))unused.replaceAll(Engine.Task::original);
        unused.removeIf(q->paper.stream().anyMatch(old->old.id().equals(q.id())||old.number().equals(q.number()))||
                Files.exists(dir(q),LinkOption.NOFOLLOW_LINKS));
        if(unused.isEmpty())throw new IOException("没有可用的替换题。");
        Collections.shuffle(unused);
        var replacement=unused.get(0);
        var updated=new ArrayList<>(paper);
        updated.set(i,replacement);
        Path d=Files.createDirectory(dir(replacement));
        try{
            PracticeFiles.blank(d,replacement);
            Properties next=(Properties)data.clone();
            next.setProperty("updated."+replacement.id(),"true");
            next.setProperty("paper",String.join(",",updated.stream().map(Engine.Task::id).toList()));
            PracticeFiles.store(root.resolve(FILE),next);
            return new ExamSession(root,updated,next);
        }catch(IOException e){
            PracticeFiles.discard(d);
            throw e;
        }
    }

    Path dir(Engine.Task q){return root.resolve("projects").resolve(q.code());}
    boolean finished(){return data.containsKey("end");}
    int answer(Engine.Task q){return Integer.parseInt(data.getProperty(q.id(),"-1"));}
    String score(Engine.Task q){return data.getProperty("score."+q.id(),"0");}
    String breakdown(Engine.Task q){return data.getProperty("parts."+q.id(),"无有效结果");}
    String report(Engine.Task q){
        String text=data.getProperty("report."+q.id(),"");
        // Hide only the old report footer. Keep the stored submission and marks intact.
        int end=text.lastIndexOf("\n\n结构相似不保证");
        int details=text.lastIndexOf("\n\n【结构特征】");
        return details>=0 && end>details && text.endsWith("算法或分数。")
                ?text.substring(0,end+1):text;
    }
    String subtotal(boolean program){return data.getProperty(program?"programs":"choices");}
    String total(){return data.getProperty("total");}
    String date(){
        return Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    String elapsed(long now){
        long stop=finished()?Long.parseLong(data.getProperty("end")):now;
        long seconds=Math.max(0,stop-start)/1000;
        return String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
    }
    public String toString(){
        return date()+"     "+(finished()?total()+" 分    用时 "+elapsed(0):"进行中");
    }
    private void commit(Properties next) throws IOException {
        PracticeFiles.store(root.resolve(FILE),next);
        data=next;
    }
    void choose(Engine.Task q,int index) throws IOException {
        if(finished() || !paper.contains(q) || q.program() || index<0 || index>3)
            throw new IllegalStateException("该选项不可修改");
        Properties next=(Properties)data.clone();
        next.setProperty(q.id(),Integer.toString(index));
        commit(next);
    }

    Path reset(Engine.Task q)throws IOException {
        if(finished()||!paper.contains(q))throw new IllegalStateException("本题无法恢复。");
        Properties next=(Properties)data.clone();
        Path backup=PracticeFiles.restoreOne(root,q,FILE,next);
        data=next;
        return backup;
    }

    // This only checks that a run corresponds to the saved files. No answer is revealed.
    String status(Engine.Task q){
        if(finished()) return score(q)+" 分";
        if(!q.program()) return answer(q)<0?"未选":String.valueOf("ABCD".charAt(answer(q)));
        Path d=dir(q);
        try {
            if(!Files.exists(d.resolve("output.check")))
                return q.template().equals(Files.readString(d.resolve("Test.java")).replace("\r\n","\n"))?"未答":"待运行";
            Engine.verify(q,d);
            return "已运行";
        } catch(Exception e){return "待检查";}
    }

    void submit(long end) throws IOException {
        if(finished()) return;
        Properties next=(Properties)data.clone();
        int choices=0;
        double programs=0;
        for(var q:paper){
            if(!q.program()){
                int points=answer(q)==q.correct()?CHOICE_POINTS:0;
                choices+=points;
                next.setProperty("score."+q.id(),""+points);
                continue;
            }
            double points=0;
            String report;
            try {
                var g=Engine.grade(q,dir(q));
                String parts="结果分    "+Ui.num(g.result())+" / "+(10-q.weight())+
                    "        代码相似度分    "+Ui.num(g.style())+" / "+q.weight();
                next.setProperty("parts."+q.id(),parts);
                report=parts+"        得分    "+Ui.num(g.total())+" / 10\n\n"+
                    Practice.reportText(q,g,"exams/"+root.getFileName()+"/projects/");
                points=g.total();
            } catch(Exception e) {
                report="本题得 0 分\n\n"+e.getMessage()+"\n\n未作答、缺少有效运行结果或无法评分的题目按 0 分计。";
            }
            programs+=points;
            next.setProperty("score."+q.id(),Ui.num(points));
            next.setProperty("report."+q.id(),report);
        }
        next.setProperty("choices",""+choices);
        next.setProperty("programs",Ui.num(programs));
        next.setProperty("total",Ui.num(choices+programs));
        next.setProperty("end",Long.toString(Math.max(start,end)));
        commit(next);
    }
}
