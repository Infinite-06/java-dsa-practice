import java.util.*;
import javax.swing.JButton;

/** Localize the presentation only. Grades and exam sessions always use the original task. */
final class ChoiceText {
    private static final Map<List<String>,Engine.Task> ENGLISH=new HashMap<>();
    private static final String KEY="choice.language";
    private final Properties state;
    private final Runnable save;
    static {
        load(Engine.tasks(false),"choices-en.tsv");
        load(Engine.archivedChoices(),"archive-choices-en.tsv");
        load(Engine.oldChoices(),"old-choices-v2-en.tsv");
    }
    ChoiceText(Properties state,Runnable save){this.state=state;this.save=save;}
    boolean english(){return "en".equals(state.getProperty(KEY));}
    JButton toggle(Runnable refresh){
        JButton b=Ui.button(english()?"中文":"English",()->{
            state.setProperty(KEY,english()?"zh":"en");
            save.run();
            refresh.run();
        },0);
        b.setName("choice.language");
        b.setToolTipText(english()?"切换到中文":"Switch to English");
        return b;
    }
    private static void load(List<Engine.Task> originals,String file){
        Map<String,String[]> byId=new HashMap<>();
        for(String line:Engine.resource(file).lines().toList()){
            String[] r=line.split("\t",-1);
            if(r.length!=8||Arrays.stream(r).anyMatch(String::isBlank)||byId.put(r[0],r)!=null)
                throw new IllegalStateException("Invalid translation in "+file+" for "+r[0]);
        }
        for(var q:originals){
            String[] r=byId.remove(q.id());
            if(r==null)throw new IllegalStateException("Missing translation for "+q.id());
            String[] d=q.data().clone();
            d[1]=switch(q.category()){
                case "复杂度与证明" -> "Complexity and proofs";
                case "排序算法" -> "Sorting";
                case "排序性质专项" -> "Sorting properties";
                case "数据结构" -> "Data structures";
                case "递归与基础算法" -> "Recursion and fundamentals";
                case "动态规划与分治" -> "DP and divide and conquer";
                case "图论" -> "Graph theory";
                default -> q.category();
            };
            System.arraycopy(r,1,d,2,6);
            d[9]=r[7];
            // Previous exam versions may share IDs while having different wording and choices.
            ENGLISH.put(List.of(q.data()),new Engine.Task(d));
        }
        if(!byId.isEmpty())throw new IllegalStateException("Unknown translations in "+file);
    }
    static Engine.Task translated(Engine.Task q){
        if(q==null||q.program())return q;
        var t=ENGLISH.get(List.of(q.data()));
        return t==null?q:q.legacy()?t.original():t;
    }
    Engine.Task view(Engine.Task q){return english()?translated(q):q;}
    static String formatOptions(Engine.Task q){
        var s=new StringBuilder(q.data()[3]).append("\n\n");
        for(int i=0;i<4;i++)s.append("ABCD".charAt(i)).append(".    ").append(q.data()[4+i]).append("\n\n");
        return s.toString();
    }
}
