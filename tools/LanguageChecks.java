import java.awt.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

/** Regression checks for translated views and the original, shared answer keys. */
final class LanguageChecks {
    static void check(boolean value,String message){
        if(!value)throw new AssertionError(message);
    }
    static <T extends Component> java.util.List<T> find(Container c,Class<T> type){
        var items=new ArrayList<T>();
        for(Component child:c.getComponents()){
            if(type.isInstance(child))items.add(type.cast(child));
            if(child instanceof Container nested)items.addAll(find(nested,type));
        }
        return items;
    }
    static void toggle(Container c){
        var buttons=find(c,JButton.class).stream().filter(b->"choice.language".equals(b.getName())).toList();
        check(buttons.size()==1,"exactly one language switch");
        buttons.get(0).doClick(0);
    }
    static void verify(Path temp)throws Exception{
        var bank=new ArrayList<>(Engine.tasks(false));
        bank.addAll(Engine.oldChoices());
        bank.addAll(Engine.archivedChoices());
        for(var q:bank){
            var t=ChoiceText.translated(q);
            check(t!=q&&t.id().equals(q.id())&&t.code().equals(q.code())&&t.correct()==q.correct(),"answer key "+q.id());
            check(ChoiceText.translated(q.original()).code().equals(q.id()),"legacy numbering");
            check(new HashSet<>(Arrays.asList(t.data()).subList(4,8)).size()==4,"translated options "+q.id());
            check((t.name()+ChoiceText.formatOptions(t)+t.explanation()).codePoints().noneMatch(
                    x->Character.UnicodeScript.of(x)==Character.UnicodeScript.HAN),"translation "+q.id());
        }
        Path home=Files.createDirectory(temp.resolve("languages"));
        var exam=ExamSession.begin(home);
        SwingUtilities.invokeAndWait(()->{
            Practice p=new Practice(home);
            p.mode(false);
            p.search.setText("Q03");
            var q=p.current;
            int correct=q.correct();
            find(p.pane,JRadioButton.class).get(correct).doClick(0);
            toggle(p.actions);
            check(p.language.english()&&p.current==q&&p.pick==correct&&p.title.getText().contains("Little o")
                    &&find(p.pane,JRadioButton.class).get(correct).isSelected(),"pending choice");
            find(p.actions,JButton.class).stream().filter(b->"Submit".equals(b.getText())).findFirst().orElseThrow().doClick(0);
            p.tab(1);toggle(p.actions);
            check(p.page==1&&p.flag(q)==2&&!p.language.english(),"submitted choice");
            toggle(p.actions);
            var restored=new Practice(home);
            check(restored.language.english()&&restored.flag(restored.current)==2,"saved language");
            restored.search.setText("successor");
            check(restored.current.code().equals("Q76"),"search in English");
            var panel=new ExamPanel(exam,p.language);
            var first=exam.paper.get(0);
            find(panel.main,JRadioButton.class).get(first.correct()).doClick(0);
            toggle(panel.main);
            check(!p.language.english()&&panel.index==0&&panel.tab==0&&exam.answer(first)==first.correct()&&
                  find(panel.main,JRadioButton.class).get(first.correct()).isSelected(),"exam choice");
            check(find(panel.main,JTextArea.class).size()==1,"hidden solution");
            panel.select(10);
            check(find(panel.main,JButton.class).stream().noneMatch(b->"choice.language".equals(b.getName())),"program view");
        });
        exam.submit(exam.start+5000);
        var report=ExamSession.history(home).get(0);
        String total=report.total();
        SwingUtilities.invokeAndWait(()->{
            var p=new ExamPanel(report);
            p.select(0);p.tab=1;p.render();
            toggle(p.main);
            var text=find(p.main,JTextArea.class).get(0).getText();
            check(text.contains(ChoiceText.translated(report.paper.get(0)).explanation())&&p.tab==1&&
                  report.total().equals(total)&&"2.00".equals(total),"translated review");
        });
        System.out.println("OK: bilingual questions, legacy content, selection, language persistence and exam review");
    }
}
