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
        System.out.println("OK: 54 prompts, scope, custom and inherited members, static and private filtering, generic chains, overloads, errors");
    }
    private static void keys(){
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
            editor.reindent();check(editor.getText().equals("void f(){\n    String s=\"}\";\n}"),"reindent");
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
        new AnswerEditor.RunJob().execute(q,d,source);
        check(Engine.grade(q,d).total()==10,"editor run");
        String invalid=source.replace(q.answer(),"bad input!");
        Files.writeString(d.resolve("Test.java"),invalid);
        try{new AnswerEditor.RunJob().execute(q,d,invalid);throw new AssertionError("invalid source");}
        catch(java.io.IOException expected){check(!Files.exists(d.resolve("output.check")),"stale marks");}
        System.out.println("OK: built-in compile, run, grade and stale-result protection");
    }
    public static void main(String[] args)throws Exception{types();SwingUtilities.invokeAndWait(EditorChecks::keys);}
}
