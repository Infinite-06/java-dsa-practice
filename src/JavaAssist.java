import java.net.URI;
import java.util.*;
import java.util.regex.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;

/** Local Java assistance. Only the public exercise frame and learner text are inputs. */
final class JavaAssist {
    record Item(String name,String detail,String insert,int priority) {}
    record Problem(int start,int end,String text) {}
    record Result(List<Item> items,List<Problem> problems) {}
    record Prefix(int start,String text,boolean member) {}
    static final String MARK="__ALG_CURSOR_8F71";
    static final String INDENT="    ";
    static final String CURSOR="\u0001";
    static final Set<String> KEYWORDS=new LinkedHashSet<>(Arrays.asList((
        "abstract assert boolean break byte case catch char class const continue default do double else enum extends "+
        "false final finally float for goto if implements import instanceof int interface long native new null package "+
        "private protected public record return short static strictfp super switch synchronized this throw throws transient "+
        "true try var void volatile while yield").split(" ")));
    private static final Pattern WORD=Pattern.compile("\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*");
    private final String pre,post;
    final Map<String,String> headers=new LinkedHashMap<>();

    JavaAssist(Engine.Task task) {
        String template=task.template();
        pre=template.substring(0,template.indexOf(Engine.BEGIN))+"\n";
        post="\n"+template.substring(template.indexOf(Engine.END)+Engine.END.length());
        if(!task.data()[6].equals("body")){
            for(String name:task.data()[5].split(",")){
                Pattern signature=task.classAndMethod()&&name.equals("Vertex")
                    ?Pattern.compile("^static class Vertex implements Comparable<Vertex>$")
                    :Pattern.compile("^[\\w<>\\[\\], ]+\\s+"+Pattern.quote(name)+"\\(.*\\)(?: throws \\w+)?$");
                template.substring(0,template.indexOf("*/")).lines().map(String::strip)
                    .filter(v->signature.matcher(v).matches()).findFirst().ifPresent(s->headers.put(name,s));
            }
        }
    }
    static Prefix prefix(String s,int pos) {
        int a=pos;
        while(a>0&&Character.isJavaIdentifierPart(s.charAt(a-1)))--a;
        int p=a;
        while(p>0&&(s.charAt(p-1)==' '||s.charAt(p-1)=='\t'))--p;
        return new Prefix(a,s.substring(a,pos),p>0&&s.charAt(p-1)=='.');
    }
    private static void snippet(List<Item> list,String key,String value){
        list.add(new Item(key,"代码片段",value,2));
    }
    List<Item> quick(String s,int pos) {
        var prefix=prefix(s,pos);
        List<Item> list=new ArrayList<>();
        if(prefix.member())return list;
        String cursor=CURSOR;
        String before=s.substring(0,prefix.start());
        String line=before.substring(before.lastIndexOf('\n')+1).strip();
        if(line.isEmpty()||line.matches("(?:public|private|protected|static|final|void|int|boolean|double|[A-Z]\\w*)[\\w\\[\\]<> ,]*")){
            for(var h:headers.entrySet()){
                String name=h.getKey(),sig=h.getValue();
                if(sig.startsWith("static class ")&&before.matches("(?s).*\\bclass\\s+"+name+"\\b.*"))continue;
                if(!before.matches("(?s).*\\b"+name+"\\s*\\([^)]*\\)\\s*(?:throws\\s+\\w+\\s*)?\\{.*") &&
                        (line.isEmpty()||sig.startsWith(line+" "))){
                    String tail=line.isEmpty()?sig:sig.substring(line.length()+1);
                    list.add(new Item(name,"题目声明  "+sig,tail+" {\n    "+cursor+"\n}",0));
                }
            }
        }
        snippet(list,"fori","for (int i = 0; i < "+cursor+"; i++) {\n    \n}");
        snippet(list,"for","for ("+cursor+") {\n    \n}");
        snippet(list,"foreach","for (var item : "+cursor+") {\n    \n}");
        snippet(list,"if","if ("+cursor+") {\n    \n}");
        snippet(list,"while","while ("+cursor+") {\n    \n}");
        snippet(list,"sout","System.out.println("+cursor+");");
        snippet(list,"sysout","System.out.println("+cursor+");");
        for(String k:KEYWORDS)list.add(new Item(k,"关键字",k,3));
        for(String type:("String StringBuilder Math System Integer Long Double Character Boolean Arrays Collections "+
                "List ArrayList LinkedList Queue Deque ArrayDeque PriorityQueue Map HashMap TreeMap Set HashSet TreeSet "+
                "Stack Comparator Objects Exception IllegalArgumentException NoSuchElementException").split(" "))
            list.add(new Item(type,"Java",type,4));
        Matcher words=WORD.matcher(JavaPad.masked(before+" "+post.substring(0,Math.max(0,post.indexOf("public class Test")))));
        while(words.find()){
            String word=words.group();
            if(word.length()>1&&!KEYWORDS.contains(word))list.add(new Item(word,"当前文件",word,6));
        }
        return list;
    }
    static List<Item> rank(List<Item> items,String query) {
        Map<String,Item> best=new LinkedHashMap<>();
        for(Item it:items){
            if(!it.name.regionMatches(true,0,query,0,query.length()))continue;
            if(it.insert.equals(query)&&it.priority!=0)continue;
            String key=it.detail.contains(" → ")?it.name+it.detail:it.name;
            best.merge(key,it,(a,b)->a.priority<=b.priority?a:b);
        }
        for(Item it:items)if(it.detail.contains(" → ")&&best.containsKey(it.name)&&best.get(it.name).priority==6)best.remove(it.name);
        return best.values().stream().sorted(Comparator
            .comparingInt((Item i)->i.name.equals(query)?0:i.name.startsWith(query)?1:2)
            .thenComparingInt(Item::priority).thenComparingInt(i->i.name.length())
            .thenComparing(Item::name)).limit(80).toList();
    }

    record Call(String name,int nameEnd,int open) {}
    static Call callAt(String s,int pos){
        String text=JavaPad.masked(s.substring(0,pos));
        int nested=0;
        for(int i=text.length()-1;i>=0;i--){
            char c=text.charAt(i);
            if(c==';'||c=='{')break;
            if(c==')')nested++;
            if(c=='('&&nested--==0){
                int end=i;
                while(end>0&&Character.isWhitespace(text.charAt(end-1)))--end;
                String name=prefix(text,end).text();
                if(!name.isEmpty()&&!KEYWORDS.contains(name))return new Call(name,end,i);
                break;
            }
        }
        return null;
    }
    List<String> signatures(String s,Call call){
        // Resolve the original receiver without carrying the unfinished argument list.
        int end=call.open()+1,depth=1;
        String clean=JavaPad.masked(s);
        while(end<clean.length()&&depth>0){
            char ch=clean.charAt(end++);
            if(ch=='(')depth++;
            if(ch==')')depth--;
            if(ch==';'||ch=='}'){end--;break;}
        }
        String probe=s.substring(0,call.nameEnd())+s.substring(end);
        return analyze(probe,call.nameEnd(),true).items().stream()
            .filter(i->i.name().equals(call.name())&&i.detail().contains(" → "))
            .map(i->i.name()+i.detail()).distinct().toList();
    }

    // A synthetic selector keeps the receiver available even for unfinished statements.
    Result analyze(String s,int pos,boolean complete) {
        Prefix p=prefix(s,pos);
        String code=s;
        if(complete){
            int end=pos;
            while(end<s.length()&&Character.isJavaIdentifierPart(s.charAt(end)))end++;
            code=s.substring(0,p.start())+MARK+"()"+s.substring(end);
        }
        String unit=pre+code+post;
        List<Item> items=new ArrayList<>();
        List<Problem> problems=new ArrayList<>();
        JavaFileObject file=new SimpleJavaFileObject(URI.create("string:///Test.java"),JavaFileObject.Kind.SOURCE){
            public CharSequence getCharContent(boolean ignore){return unit;}
        };
        var compiler=ToolProvider.getSystemJavaCompiler();
        if(compiler==null)return new Result(items,problems);
        var diagnostics=new DiagnosticCollector<JavaFileObject>();
        try(var fm=compiler.getStandardFileManager(diagnostics,Locale.getDefault(),null)){
            var javac=(JavacTask)compiler.getTask(null,fm,diagnostics,List.of("-proc:none","-Xlint:none","-implicit:none"),null,List.of(file));
            CompilationUnitTree tree=javac.parse().iterator().next();
            javac.analyze();
            if(complete){
                Trees trees=Trees.instance(javac);
                var types=javac.getTypes();
                var elements=javac.getElements();
                new TreePathScanner<Void,Void>(){
                    @Override public Void visitMemberSelect(MemberSelectTree node,Void v){
                        if(!node.getIdentifier().contentEquals(MARK))return super.visitMemberSelect(node,v);
                        var receiver=new TreePath(getCurrentPath(),node.getExpression());
                        var type=trees.getTypeMirror(receiver);
                        if(type==null)return null;
                        if(type.getKind()==TypeKind.ARRAY){
                            items.add(new Item("length","int  ·  数组长度","length",0));
                            items.add(new Item("clone","复制数组","clone()",1));
                        }else if(type instanceof DeclaredType dt && dt.asElement() instanceof TypeElement owner){
                            boolean stat=trees.getElement(receiver) instanceof TypeElement &&
                                !Set.of("this","super").contains(node.getExpression().toString());
                            var scope=trees.getScope(getCurrentPath());
                            for(Element m:elements.getAllMembers(owner)){
                                if(stat&&!m.getModifiers().contains(Modifier.STATIC))continue;
                                if(!trees.isAccessible(scope,m,dt))continue;
                                offer(m,types.asMemberOf(dt,m));
                            }
                        }
                        return null;
                    }
                    @Override public Void visitIdentifier(IdentifierTree node,Void v){
                        if(!node.getName().contentEquals(MARK))return super.visitIdentifier(node,v);
                        for(var scope=trees.getScope(getCurrentPath());scope!=null;scope=scope.getEnclosingScope()){
                            for(var el:scope.getLocalElements())if(switch(el.getKind()){
                                case LOCAL_VARIABLE,PARAMETER,EXCEPTION_PARAMETER,RESOURCE_VARIABLE,BINDING_VARIABLE -> true;
                                default -> false;
                            }) offer(el,el.asType());
                            var owner=scope.getEnclosingClass();
                            if(owner!=null)for(var el:owner.getEnclosedElements())offer(el,el.asType());
                            if(owner==null)break;
                        }
                        return null;
                    }
                    void offer(Element el,TypeMirror type){
                        String n=el.getSimpleName().toString();
                        if(n.isEmpty()||n.equals(MARK)||n.startsWith("<"))return;
                        String info=type.toString().replace("java.lang.","").replace("java.util.","").replace(",",", ");
                        if(el.getKind()==ElementKind.METHOD&&type instanceof ExecutableType e){
                            boolean args=!e.getParameterTypes().isEmpty();
                            info=info.replace(")",") → ");
                            int priority=el.getEnclosingElement().toString().equals("java.lang.Object")?7:2;
                            items.add(new Item(n,info,n+"("+(args?CURSOR:"")+")",priority));
                        }else if(el.getKind().isField()||el.getKind()==ElementKind.PARAMETER||el.getKind()==ElementKind.LOCAL_VARIABLE
                            ||el.getKind()==ElementKind.EXCEPTION_PARAMETER||el.getKind()==ElementKind.BINDING_VARIABLE)
                            items.add(new Item(n,info,n,1));
                    }
                }.scan(tree,null);
            }else{
                for(var d:diagnostics.getDiagnostics()){
                    if(d.getKind()!=Diagnostic.Kind.ERROR)continue;
                    int a=(int)d.getStartPosition()-pre.length();
                    if(a<0||a>s.length())continue;
                    int b=(int)d.getEndPosition()-pre.length();
                    if(a==s.length()&&a>0)a--;
                    problems.add(new Problem(a,Math.min(s.length(),Math.max(a+1,b)),d.getMessage(Locale.getDefault())));
                }
            }
        }catch(Exception ignored){
            // javac recovery can leave missing symbols while a declaration is being typed.
        }
        return new Result(items,problems);
    }
}
