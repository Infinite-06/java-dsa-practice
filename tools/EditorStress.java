import java.awt.datatransfer.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.*;
import javax.swing.text.Element;

/** Optional repeatable headless editor stress run. No real user files or system clipboard. */
public class EditorStress {
    static int edits,layouts,checks;
    static long max;
    static volatile long beat=System.nanoTime();
    static final Random random=new Random(2115001);
    static final Clipboard clipboard=new Clipboard("editor-test");
    static final BufferedImage image=new BufferedImage(800,520,BufferedImage.TYPE_INT_RGB);
    static void verify(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason+" after "+edits+" edits / "+layouts+" repaints");
    }
    static void key(JavaPad p,String name){
        var action=p.getInputMap().get(KeyStroke.getKeyStroke(name));
        p.getActionMap().get(action).actionPerformed(new java.awt.event.ActionEvent(p,1001,name));
    }
    static void check(JavaPad p,boolean paint){
        int n=p.getDocument().getLength();
        verify(p.getSelectionStart()>=0&&p.getSelectionEnd()<=n,"selection");
        Element root=p.getDocument().getDefaultRootElement();
        int offset=0;
        for(int i=0;i<root.getElementCount();i++){
            Element row=root.getElement(i);
            for(int j=0;j<row.getElementCount();j++){
                Element leaf=row.getElement(j);
                verify(offset==leaf.getStartOffset()&&leaf.getEndOffset()>offset,"style offset");
                offset=leaf.getEndOffset();
            }
        }
        verify(offset==n+1,"end");
        if(paint){
            var g=image.createGraphics();
            try{p.getPreferredSize();p.paint(g);}finally{g.dispose();}
            layouts++;
        }
        checks++;
    }
    static void mutate(JavaPad p){
        int length=p.getDocument().getLength();
        int i=random.nextInt(length+1);
        p.select(i,random.nextInt(4)==0?Math.min(i+random.nextInt(25),length):i);
        switch(random.nextInt(24)){
            case 0 -> p.newline();
            case 1 -> p.erase();
            case 2 -> p.block(0);
            case 3 -> p.block(-1);
            case 4 -> p.block(1);
            case 5 -> key(p,"alt UP");
            case 6 -> key(p,"alt DOWN");
            case 7 -> key(p,"alt shift UP");
            case 8 -> key(p,"alt shift DOWN");
            case 9 -> key(p,"control shift K");
            case 10 -> p.reindent();
            case 11 -> p.copyTo(clipboard,true);
            case 12 -> p.pasteFrom(clipboard);
            case 13 -> p.copyTo(clipboard,false);
            case 14 -> p.change(i,p.getSelectionEnd()," /* 中文 */\nint key=-1;");
            case 15 -> {if(i<length)key(p,"DELETE");}
            case 16 -> key(p,"control ENTER");
            default -> {
                String alphabet="int x=0;/*注释*/<>[]{}.,'\"\\+!-_";
                p.type(alphabet.charAt(random.nextInt(alphabet.length())));
            }
        }
    }
    static void trial(Engine.Task q,int round){
        var p=new JavaPad(q,"void f(){\n    for(int i=0;i<a.length;i++){\n        a[i] = 2;\n    }\n}",17);
        p.setSize(800,520);
        try{
            var history=new ArrayList<String>();
            history.add(p.getText());
            for(int i=0;i<70;i++){
                long start=System.nanoTime();
                mutate(p);
                edits++;
                if(!p.getText().equals(history.get(history.size()-1)))history.add(p.getText());
                if(i%4==0)p.colorize();
                check(p,i%7==0);
                max=Math.max(max,System.nanoTime()-start);
                beat=System.nanoTime();
            }
            for(int step:new int[]{-1,1}){
                for(int i=step<0?history.size()-2:1;i>=0&&i<history.size();i+=step){
                    key(p,step==-1?"control Z":"control Y");
                    edits++;
                    verify(p.getText().equals(history.get(i)),"round "+round+" step "+step+" at "+i);
                    if(i%3==0)p.colorize();
                    check(p,i%5==0);
                    beat=System.nanoTime();
                }
            }
        }finally{p.dispose();}
    }
    static void large(Engine.Task q){
        var pad=new JavaPad(q,"",1);pad.setSize(800,520);
        try{
            for(String s:List.of("int key=arr[i]+1; // 取值\n".repeat(300),
                    "int key=arr[i]+1; // 取值\n".repeat(1200),
                    "String s=\""+"a".repeat(12000)+"\";",
                    "int a=1;\n".repeat(7000))){
                long start=System.nanoTime();
                clipboard.setContents(new StringSelection(s),null);
                pad.selectAll();pad.pasteFrom(clipboard);pad.colorize();check(pad,true);
                verify(s.equals(pad.getText()),"paste");
                long pasted=System.nanoTime();
                pad.reindent();pad.colorize();check(pad,true);
                if(!pad.getText().equals(s))key(pad,"control Z");
                verify(pad.getText().equals(s),"large undo");
                beat=System.nanoTime();
                System.out.printf("chars=%d paste+paint=%dms format+paint+undo=%dms%n",
                    s.length(),(pasted-start)/1000000,(beat-pasted)/1000000);
            }
        }finally{pad.dispose();}
    }
    public static void main(String[] args)throws Exception{
        var watchdog=new Thread(()->{
            while(true){
                try{Thread.sleep(1000);}catch(InterruptedException e){return;}
                if(System.nanoTime()-beat>15000000000L){
                    for(var entry:Thread.getAllStackTraces().entrySet())if(entry.getKey().getName().startsWith("AWT-Event"))
                        for(var frame:entry.getValue())System.err.println(frame);
                    Runtime.getRuntime().halt(9);
                }
            }
        });
        watchdog.setDaemon(true);watchdog.start();
        var tasks=Engine.tasks(true);
        int rounds=args.length==0?162:Integer.parseInt(args[0]);
        for(int i=0;i<rounds;i++){
            int n=i;
            SwingUtilities.invokeAndWait(()->trial(tasks.get(n%tasks.size()),n));
        }
        System.out.printf("rounds=%d edits=%d checks=%d repaints=%d maxEditMs=%d%n",rounds,edits,checks,layouts,max/1000000);
        SwingUtilities.invokeAndWait(()->large(tasks.get(0)));
        System.out.println("Stress OK");
    }
}
