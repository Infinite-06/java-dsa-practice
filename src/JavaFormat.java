import java.util.*;
import java.util.regex.*;

/** Whitespace-only formatter for a method or a group of methods, including incomplete code. */
final class JavaFormat {
    private static final Pattern TOKEN=Pattern.compile(
        "//[^\\n]*|/\\*(?s:.*?)(?:\\*/|\\z)|\"(?:\\\\.|[^\"\\\\\\n])*+(?:\"|(?=\\n|\\z))|'(?:\\\\.|[^'\\\\\\n])*+(?:'|(?=\\n|\\z))|"+
        "\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*|(?:\\d|\\.\\d)(?:[eEpP][+-]|[\\w.])*+|"+
        ">>>=|>>>|>>=|<<=|>>|<<|\\.\\.\\.|::|->|\\+\\+|--|&&|\\|\\||[!<>=*/%+&|^-]=|\\S");
    private static final Set<String> CONTROL=Set.of("for","if","switch","while","catch","synchronized","try","return","throw","assert");
    private static final Set<String> OPERATORS=Set.of("+","-","*","/","%","&","|","^","<",">","?","=",":","->","<<",">>",">>>","&&","||");
    private static boolean operator(String t){return OPERATORS.contains(t)||t.endsWith("=");}
    private static boolean unary(String t,String prev){
        return (t.equals("+")||t.equals("-")||t.equals("++")||t.equals("--")||t.equals("!")||t.equals("~")) &&
            (prev.isEmpty()||operator(prev)||Set.of("(","[","{",",",";","return","case","throw").contains(prev));
    }
    private static boolean space(String p,String t,boolean prefix,boolean generic){
        if(p.isEmpty()||t.equals(";")||t.equals(",")||t.equals(")")||t.equals("]")||t.equals(".")||t.equals("::"))return false;
        if(p.equals("(")||p.equals("[")||p.equals(".")||p.equals("::")||p.equals("@")||prefix)return false;
        if(t.equals("++")||t.equals("--"))return operator(p)||p.equals("return")||p.equals(",")||p.equals(";");
        if(generic&&(p.equals("<")||t.matches(">+")))return false;
        if(t.equals("("))return CONTROL.contains(p)||operator(p)||p.equals(",")||p.equals(";");
        if(t.equals("["))return operator(p)||p.equals(",");
        return true;
    }
    static String format(String s){
        if(s.length()>60000||s.contains("\"\"\"")||s.contains("\\u"))return s;
        StringBuilder out=new StringBuilder();
        var tokens=TOKEN.matcher(s);
        int end=0,level=0,parens=0,generics=0;
        String p="";
        boolean prefix=false,continuation=false;
        var heads=new ArrayDeque<String>();
        while(tokens.find()){
            String t=tokens.group();
            String gap=s.substring(end,tokens.start());
            boolean newline=gap.indexOf('\n')>=0;
            boolean comment=t.startsWith("//")||t.startsWith("/*");
            boolean trailing=comment&&!newline;
            boolean close=t.equals("}");
            if(close)level=Math.max(0,level-1);
            boolean afterClose=p.equals("}")&&!Set.of("else","catch","finally","while",";",",",")","]",".").contains(t);
            boolean split=(p.equals("{")&&!close)||close&&!p.equals("{")||afterClose||(p.equals(";")&&parens==0);
            boolean genericStart=t.equals("<")&&(!p.isEmpty()&&Character.isUpperCase(p.codePointAt(0))||p.equals(".")||p.equals("new"));
            if(genericStart)generics++;
            if(!p.isEmpty()){
                if(newline||split&&!trailing){
                    out.append('\n');
                    if(gap.indexOf('\n')!=gap.lastIndexOf('\n'))out.append('\n');
                    int indent=level+(parens>0&&!t.equals(")")||continuation&&!t.equals("{")&&!close?1:0);
                    out.append(JavaAssist.INDENT.repeat(Math.min(indent,80)));
                }else if(!genericStart&&!(p.equals("{")&&close)&&space(p,t,prefix,generics>0)){
                    out.append(' ');
                }
            }
            out.append(t);
            if(generics>0&&t.matches(">+"))generics=Math.max(0,generics-t.length());
            if(t.equals(";")||t.equals("{"))generics=0;
            if(!comment){
                continuation=false;
                if(t.equals("{"))level++;
                if(t.equals("(")){parens++;heads.push(p);}
                if(t.equals(")")&&parens>0){parens--;continuation=Set.of("for","if","while").contains(heads.pop());}
                if(t.equals("else"))continuation=true;
            }
            prefix=unary(t,p);
            p=t;end=tokens.end();
        }
        if(s.endsWith("\n")&&!out.isEmpty())out.append('\n');
        String result=out.toString();
        // Never merge tokens (e.g. a + +b), modify literals, or consume a line comment.
        var a=TOKEN.matcher(s);var b=TOKEN.matcher(result);
        while(a.find())if(!b.find()||!a.group().equals(b.group()))return s;
        return b.find()?s:result;
    }
    static int map(String old,String next,int pos){
        if(pos==old.length())return next.length();
        var a=TOKEN.matcher(old);var b=TOKEN.matcher(next);
        while(a.find()&&b.find()){
            if(pos<=a.start())return b.start();
            if(pos<=a.end())return b.start()+pos-a.start();
        }
        return next.length();
    }
}
