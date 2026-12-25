import java.awt.datatransfer.Clipboard;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

final class EditorChecks {
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static Engine.Task task(String code){
        return Engine.tasks(true).stream().filter(q->q.code().equals(code)).findFirst().orElseThrow();
    }
    private static List<JavaAssist.Item> items(JavaAssist assist,String code){
        int p=code.indexOf('|');
        return assist.analyze(code.replace("|",""),p,true).items();
    }
    private static void expect(List<JavaAssist.Item> items,String... names){
        for(String name:names)check(items.stream().anyMatch(i->name.equals(i.name())),"completion "+name+": "+items);
    }
    private static void types(){
        for(var q:Engine.tasks(true)){
            var assist=new JavaAssist(q);
            int n=q.data()[6].equals("body")?0:q.data()[5].split(",").length;
            check(assist.headers.size()==n,"header "+q.code());
        }
        var a=new JavaAssist(task("P11"));
        expect(items(a,"void test(Node node){node.|}"),"prev","next","key");
        expect(items(a,"void test(Node node){this.|}"),"search","nil","test");
        expect(items(a,"void test(Node node){int count=0; |}"),"node","count","nil","search");
        expect(items(a,"void test(int[] array){array.|}"),"length");
        expect(items(a,"void test(){Math.|}"),"max","min","abs");
        expect(items(new JavaAssist(task("P10")),"nil.|"),"key","next");
        expect(items(new JavaAssist(task("P25")),"void demo(TreeNode node){node.|}"),"left","right","parent","key");
        String source="class Base { int inherited; } class Entry extends Base { String name; static int total; "+
            "Entry next; int cost(int n){return n;} } void demo(Entry e,List<Entry> list){";
        var user=items(a,source+"list.get(0).next.|}");
        expect(user,"cost","name","inherited","next");
        check(user.stream().anyMatch(i->i.name().equals("cost")&&i.detail().equals("(int) → int")),"function type");
        var stat=items(a,source+"Entry.|}");
        expect(stat,"total");
        check(stat.stream().noneMatch(i->i.name().equals("name")),"static receiver");
        var strings=items(a,source+"e.name.|}");
        expect(strings,"length","substring");
        check(strings.stream().noneMatch(i->i.name().equals("value")),"private String field");
        String call=source+"e.cost(1);}";
        var at=JavaAssist.callAt(call,call.indexOf("1)"));
        check(a.signatures(call,at).contains("cost(int) → int"),"parameter hints");
        check(!a.analyze("void test(){ int n = true; }",0,false).problems().isEmpty(),"compiler diagnostic");
        check(a.analyze("void test(){ int n = 2; }",0,false).problems().isEmpty(),"ignore missing tasks outside answer");
        System.out.println("OK: "+Engine.tasks(true).size()+" prompts, scope, custom and inherited members, static and private filtering, generic chains, overloads, errors");
    }
    private static void key(JavaPad pad,String key){
        Object action=pad.getInputMap().get(KeyStroke.getKeyStroke(key));
        pad.getActionMap().get(action).actionPerformed(null);
    }
    private static void checkLayout(JavaPad pad){
        pad.colorize();
        var root=pad.getDocument().getDefaultRootElement();
        int offset=0;
        for(int i=0;i<root.getElementCount();i++){
            var line=root.getElement(i);
            for(int j=0;j<line.getElementCount();j++){
                var leaf=line.getElement(j);
                check(leaf.getStartOffset()==offset&&leaf.getEndOffset()>offset,"invalid text range");
                offset=leaf.getEndOffset();
            }
        }
        check(offset==pad.getDocument().getLength()+1,"invalid document end");
        pad.getPreferredSize();
    }
    private static void repaintAfterUndo(){
        var pad=new JavaPad(task("P03"),"void f(){\n    \n}",17);
        try{
            pad.setSize(700,480);
            pad.setCaretPosition(pad.getText().indexOf("    ")+4);
            String keys="int key = p[i];\nint j = i - 1;\nwhile (j >= 0 && p[j] < key) {";
            var steps=new ArrayList<String>();
            steps.add(pad.getText());
            for(char c:keys.toCharArray()){
                if(c=='\n')pad.newline();else pad.type(c);
                if(steps.size()%5==0)checkLayout(pad);
                if(!pad.getText().equals(steps.get(steps.size()-1)))steps.add(pad.getText());
            }
            for(int i=steps.size()-2;i>=0;i--){
                key(pad,"control Z");checkLayout(pad);
                check(pad.getText().equals(steps.get(i)),"undo "+i);
            }
            for(int i=1;i<steps.size();i++){
                key(pad,"control Y");checkLayout(pad);
                check(pad.getText().equals(steps.get(i)),"redo "+i);
            }
            String raw="void f(){for(int i=0;i<a.length;i++){a[i]=-1;}}";
            pad.setText(raw);pad.setCaretPosition(raw.indexOf("length"));
            pad.reindent();
            check(pad.getText().equals("void f() {\n    for (int i = 0; i < a.length; i++) {\n        a[i] = -1;\n    }\n}"),"format code");
            check(pad.getCaretPosition()==pad.getText().indexOf("length"),"format caret");
            checkLayout(pad);key(pad,"control Z");checkLayout(pad);
            check(pad.getText().equals(raw),"undo format");
            String sample="String s=\"{a=1;}\"; // keep   comment\nchar c=';';";
            check(JavaFormat.format(sample).equals("String s = \"{a=1;}\"; // keep   comment\nchar c = ';';"),"format literals");
            for(var q:Engine.tasks(true)){
                String formatted=JavaFormat.format(q.answer());
                check(formatted.equals(JavaFormat.format(formatted)),"format twice "+q.code());
            }
        }finally{pad.dispose();}
        System.out.println("OK: styled undo, redo, layout, formatting, cursor and all task variants");
    }
    private static void alignedColumns(){
        String code="int i = 0;",row="    "+code;
        var pad=new JavaPad(task("P01"),"{\n"+row+"\n    \n}",17);
        // A hidden native peer gives Swing the actual screen transform. On Windows
        // run with -Dsun.java2d.uiScale=1.5 to reproduce fractional cell advances.
        var frame=java.awt.GraphicsEnvironment.isHeadless()?null:new JFrame();
        try{
            if(frame!=null){frame.add(pad);frame.pack();}
            pad.setSize(800,360);
            pad.setCaretPosition(pad.getText().lastIndexOf('\n'));
            for(char c:code.toCharArray()){pad.type(c);pad.colorize();}
            int a=2,b=a+row.length()+1;
            check(pad.getText().equals("{\n"+row+"\n"+row+"\n}"),"same text");
            int initial=pad.getFont().getSize();
            for(int i=11;i<initial;i++)key(pad,"control MINUS");
            for(int size=11;size<=28;size++){
                if(size>11)key(pad,"control EQUALS");
                check(pad.getFont().getSize()==size,"zoom");
                pad.getPreferredSize();
                int cell=pad.getFontMetrics(pad.getFont()).charWidth('0');
                double x=pad.modelToView2D(a).getX();
                for(int start:new int[]{a,b})for(int i=0;i<=row.length();i++){
                    var r=pad.modelToView2D(start+i);
                    check(r.getX()==x+i*cell,"column "+i+" at "+r+" expected "+(x+i*cell));
                    var point=new java.awt.geom.Point2D.Double(r.getX(),r.getCenterY());
                    check(pad.viewToModel2D(point)==start+i,"caret hit "+(start+i));
                }
            }
        }catch(javax.swing.text.BadLocationException e){throw new AssertionError(e);}
        finally{pad.dispose();if(frame!=null)frame.dispose();}
        System.out.println("OK: typed and pasted columns, caret and click positions across zoom levels");
    }
    private static void keys(){
        KeyChecks.verify();
        alignedColumns();
        repaintAfterUndo();
        var editor=new JavaPad(task("P01"),"",20);
        try{
            var cb=new Clipboard("private test");
            editor.type('{');editor.newline();
            check(editor.getText().equals("{\n    \n}")&&editor.getCaretPosition()==6,"paired braces");
            editor.type('(');editor.erase();
            check(editor.getText().equals("{\n    \n}"),"paired delete");
            editor.type('"');editor.type('(');
            check(editor.getText().contains("\"(\""),"string pairing");
            editor.setText("one\ntwo");editor.setCaretPosition(2);
            editor.copyTo(cb,false);editor.setCaretPosition(5);editor.pasteFrom(cb);
            check(editor.getText().equals("one\none\ntwo"),"copy line");
            editor.copyTo(cb,true);
            check(editor.getText().equals("one\none"),"cut line");
            editor.select(0,2);editor.copyTo(cb,true);editor.pasteFrom(cb);
            check(editor.getText().equals("one\none"),"cut selection");
            editor.selectAll();editor.block(1);editor.block(-1);editor.block(0);
            check(editor.getText().equals("// one\n// one"),"bulk editing");
            editor.block(0);check(editor.getText().equals("one\none"),"uncomment");
            editor.setText("void f(){\nString s=\"}\";\n}");
            editor.reindent();check(editor.getText().equals("void f() {\n    String s = \"}\";\n}"),"reindent");
            editor.setText("fori");editor.setCaretPosition(4);
            var ranked=JavaAssist.rank(new JavaAssist(task("P01")).quick("fori",4),"fori");
            editor.apply(ranked.get(0));editor.type('5');editor.tab(false);
            check(editor.getText().contains("i < 5;")&&editor.getText().substring(editor.getCaretPosition()).startsWith("\n}"),"snippet stop");
            editor.setText("abc");editor.selectAll();editor.type('[');check(editor.getText().equals("[abc]"),"wrap");
        }finally{editor.dispose();}
        System.out.println("OK: clipboard, line operations, pairs, comments, indentation and snippet tab stops");
    }
    static void verify(Path temp)throws Exception{
        types();SwingUtilities.invokeAndWait(EditorChecks::keys);
        var q=task("P01");
        Path d=Files.createDirectory(temp.resolve("built in"));
        PracticeFiles.blank(d,q);
        String source=q.template().replace("// TODO",q.answer());
        Files.writeString(d.resolve("Test.java"),source);
        var job=new AnswerEditor.RunJob();
        String printed=job.execute(q,d,source);
        check(job.log.empty(),"silent code has no console entries");
        check(printed.lines().toList().equals(List.of(q.cases().get(0)+"  ->  "+q.expected().get(0))),"one console example");
        check(Files.readAllLines(d.resolve("output.dat")).equals(q.expected()),"full outputs");
        check(Engine.grade(q,d).total()==10,"editor run");
        String debug=source.replace("void sort(int[] a) {","void sort(int[] a) { System.out.print(\"甲\"); System.err.println(\"乙\"); System.out.print(\"尾\");");
        Files.writeString(d.resolve("Test.java"),debug);
        check(job.execute(q,d,debug).equals(printed),"same single sample");
        String expected=("甲乙"+System.lineSeparator()+"尾").repeat(q.cases().size());
        check(job.log.page(0).equals(expected),"only actual prints in original order");
        check(Engine.grade(q,d).total()==10,"no grading pollution");
        var pages=new RawConsole.Log();
        Path raw=d.resolve("trace.tmp");
        String longText="a".repeat(RawConsole.Log.PAGE-1)+"中"+"b".repeat(RawConsole.Log.PAGE-3)+"\r\n😀\n尾";
        Files.writeString(raw,longText);
        pages.collect(raw);
        check(pages.pages()==3&&(pages.page(0)+pages.page(1)+pages.page(2)).equals(longText),"UTF-8, CRLF and long log");
        SwingUtilities.invokeAndWait(()->{
            var view=new RawConsole();
            view.display(job.log);
            check(view.area.getText().equals(expected.replace("\r\n","\n")),"raw console only");
            view.display(pages);
            view.next.doClick();view.next.doClick();
            check(view.area.getText().endsWith("尾")&&!view.next.isEnabled(),"last page");
            view.prev.doClick();check(view.index()==1,"previous page");
        });
        pages.close();
        System.out.println("OK: silent output, raw stdout/stderr, unchanged scores and Unicode across pages");
        String changed=source.replace(q.answer(),q.answer().replaceFirst("\\{","{ if (a.length == 0) throw new AssertionError();"));
        Files.writeString(d.resolve("Test.java"),changed);
        String sample=job.execute(q,d,changed);
        check(job.log.empty(),"no generated error messages or stale output");
        var missed=Engine.grade(q,d);
        check(sample.equals(printed)&&missed.passed()==q.cases().size()-1&&missed.result()==0
                &&missed.style()>0&&missed.total()==missed.style(),"one hidden failure removes all result points");
        String invalid=source.replace(q.answer(),"bad input!");
        Files.writeString(d.resolve("Test.java"),invalid);
        try{new AnswerEditor.RunJob().execute(q,d,invalid);throw new AssertionError("invalid source");}
        catch(java.io.IOException invalidSource){check(!Files.exists(d.resolve("output.check")),"stale marks");}
        System.out.println("OK: built-in compile, run, grade and stale-result protection");
    }
    public static void main(String[] args)throws Exception{types();SwingUtilities.invokeAndWait(EditorChecks::keys);}
}
