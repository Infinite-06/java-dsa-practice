import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Only exclusions are stored. New questions start enabled, even after renumbering. */
final class ExamScope {
    static final String FILE="exam-scope.properties";
    final List<Engine.Task> choices=Engine.tasks(false), programs=Engine.tasks(true);
    private final Set<String> excluded=new TreeSet<>();

    static ExamScope load(Path home)throws IOException{
        var scope=new ExamScope();
        Path file=home.resolve(FILE);
        if(Files.notExists(file))return scope;
        var data=new Properties();
        try(var in=Files.newInputStream(file)){data.load(in);}
        String ids=data.getProperty("excluded","");
        if(!ids.isEmpty())scope.excluded.addAll(Arrays.asList(ids.split(",")));
        return scope;
    }

    void save(Path home)throws IOException{
        if(!problem().isEmpty())throw new IOException(problem());
        var data=new Properties();
        data.setProperty("excluded",String.join(",",excluded));
        PracticeFiles.store(home.resolve(FILE),data);
    }

    boolean selected(Engine.Task q){return !excluded.contains(q.id());}
    void select(Collection<Engine.Task> tasks,boolean enabled){
        for(var q:tasks)if(enabled)excluded.remove(q.id());else excluded.add(q.id());
    }
    void reset(){excluded.clear();}
    static int countAll(List<Engine.Task> tasks){return Engine.groups(tasks).size();}
    int count(List<Engine.Task> tasks){
        return (int)tasks.stream().filter(this::selected).map(Engine.Task::number).distinct().count();
    }
    int sortingCount(){
        return (int)choices.stream().filter(this::selected).filter(ExamSession::sortingProperty).count();
    }
    String summary(){
        return "单选题 "+count(choices)+" 道（排序性质 "+sortingCount()+" 道）    编程题 "+count(programs)+" 道";
    }
    String problem(){
        int a=ExamSession.CHOICES-count(choices), b=ExamSession.PROGRAMS-count(programs);
        var missing=new ArrayList<String>();
        if(a>0)missing.add(a+" 道单选题");
        if(b>0)missing.add(b+" 个不同的编程题号");
        return missing.isEmpty()?"":"还需勾选 "+String.join("、",missing);
    }
}
