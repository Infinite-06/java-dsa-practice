import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import javax.swing.SwingUtilities;

final class ExamScopeChecks {
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static Set<String> codes(List<Engine.Task> tasks){
        var selected=new HashSet<String>();
        for(var t:tasks)selected.add(t.code());
        return selected;
    }
    private static void controls(){
        var scope=new ExamScope();
        var lang=new ChoiceText(new Properties(),()->{});
        var p=new ExamScopePanel(scope,lang,()->{},()->{});
        check(p.checks.size()==109&&p.checks.values().stream().allMatch(b->b.isSelected()),"scope default");
        p.search.setText("Q109");p.clear.doClick(0);
        check(scope.count(scope.choices)==108&&!p.checks.get("Q109").isSelected(),"filtered clear");
        p.search.setText("Q28");p.clear.doClick(0);
        check(scope.sortingCount()==31,"displayed number maps to stable ID");
        p.search.setText("no-such-question");
        check(!p.selectAll.isEnabled()&&!p.clear.isEnabled(),"no matches");
        p.search.setText("");p.clear.doClick(0);
        check(!p.save.isEnabled()&&scope.count(scope.choices)==0,"short choices");
        p.selectAll.doClick(0);
        for(int i=0;i<p.sections.getModel().getSize();i++)
            if(p.sections.getModel().getElementAt(i).title().equals("全部编程题"))p.sections.setSelectedIndex(i);
        check(p.save.isEnabled()&&p.checks.size()==60,"default programs");
        p.search.setText("P42");
        check(p.checks.size()==3&&p.parents.size()==1,"group search");
        var parent=p.parents.keySet().iterator().next();
        parent.doClick(0);
        check(scope.count(scope.programs)==49,"disable whole group");
        p.checks.get("P42-C").doClick(0);
        check(scope.count(scope.programs)==50&&parent.getIcon()!=null,"partial group");
        p.search.setText("P42-A");p.selectAll.doClick(0);
        p.search.setText("P42");
        check(!p.checks.get("P42-B").isSelected()&&p.checks.get("P42-C").isSelected(),"filtered family");
        p.search.setText("");p.clear.doClick(0);
        check(!p.save.isEnabled()&&scope.count(scope.programs)==0,"short programs");
        p.reset.doClick(0);
        check(p.save.isEnabled()&&p.checks.values().stream().allMatch(b->b.isSelected()),"restore all");
    }
    static void verify(Path temp)throws Exception{
        Path home=Files.createDirectory(temp.resolve("scope"));
        var scope=ExamScope.load(home);
        check(scope.count(scope.choices)==109&&scope.count(scope.programs)==50,"first use");
        var keep=Set.of("P01","P02","P03","P04","P05","P06-B","P07","P42-C");
        scope.select(scope.programs.stream().filter(q->!keep.contains(q.code())).toList(),false);
        scope.select(scope.choices,false);
        scope.select(scope.choices.subList(0,8),true);
        scope.select(scope.choices.subList(27,29),true);
        scope.save(home);
        var restored=ExamScope.load(home);
        for(int i=0;i<100;i++){
            var paper=ExamSession.draw(restored);
            check(codes(paper.subList(10,18)).equals(keep),"exact programs");
            check(paper.stream().allMatch(restored::selected)&&paper.stream().filter(ExamSession::sortingProperty).count()==2,"two sorting");
        }
        var started=ExamSession.begin(home);
        check(codes(started.paper.subList(10,18)).equals(keep),"use saved selection");
        restored.select(restored.choices.subList(0,1),false);
        restored.select(restored.programs.stream().filter(q->q.code().equals("P42-C")).toList(),false);
        try{restored.save(home);throw new AssertionError("scope too small");}catch(IOException expected){}
        check(ExamScope.load(home).problem().isEmpty(),"keep saved scope");
        restored.reset();
        restored.select(restored.choices.stream().filter(ExamSession::sortingProperty).toList(),false);
        restored.select(restored.programs.stream().filter(q->!q.category().equals("排序算法")).toList(),false);
        restored.save(home);
        for(int i=0;i<100;i++){
            var paper=ExamSession.draw(restored);
            check(paper.size()==18&&paper.stream().map(Engine.Task::number).distinct().count()==18
                    &&paper.stream().allMatch(restored::selected),"one section and no sorting property");
        }
        check(codes(ExamSession.history(home).get(0).paper).equals(codes(started.paper)),"resume unchanged");
        var random=new Random(165);
        for(int i=0;i<1000;i++){
            restored.reset();
            for(var q:restored.choices)if(random.nextInt(5)!=0)restored.select(List.of(q),false);
            for(var q:restored.programs)if(random.nextInt(4)!=0)restored.select(List.of(q),false);
            if(!restored.problem().isEmpty()){
                try{ExamSession.draw(restored);throw new AssertionError("undersized draw");}catch(IOException expected){}
                continue;
            }
            var paper=ExamSession.draw(restored);
            check(paper.size()==18&&paper.stream().map(Engine.Task::number).distinct().count()==18
                    &&paper.stream().allMatch(restored::selected)&&paper.stream().filter(ExamSession::sortingProperty).count()
                    >=Math.min(5,restored.sortingCount()),"random draw");
        }
        SwingUtilities.invokeAndWait(ExamScopeChecks::controls);
        System.out.println("OK: exam scope controls, exclusions, variants, quotas, persistence, resume and 1000 random scopes");
    }
}