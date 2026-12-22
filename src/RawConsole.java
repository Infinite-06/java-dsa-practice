import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;
import javax.swing.*;

/** Raw output of the current editor run. No reads of the case list or grading files. */
final class RawConsole extends Ui {
    // Only instrument the temporary copy of the runner, after the learner's code.
    // The grading buffer still gets exactly the bytes it received before.
    static String instrument(String source) throws IOException {
        int end=source.lastIndexOf(Engine.END);
        if(end<0)end=Pattern.compile("/\\*{10}\\h*End\\h*\\*{10}/").matcher(source)
                .results().mapToInt(r->r.end()).max().orElse(-1);
        Matcher match=Pattern.compile("new\\s+ByteArrayOutputStream\\s*\\(\\s*\\)").matcher(source);
        if(end<0||!match.find(end))throw new IOException("无法识别本题的输出框架。");
        return source.substring(0,match.start())+"new AlgEditorPrintBuffer()"+source.substring(match.end())+"""

            final class AlgEditorPrintBuffer extends java.io.ByteArrayOutputStream {
                private static final java.io.PrintStream raw = open();
                private static java.io.PrintStream open(){
                    try { return new java.io.PrintStream(System.getProperty("alg.editor.prints")); }
                    catch(java.io.IOException e){ throw new java.io.UncheckedIOException(e); }
                }
                @Override public synchronized void write(int v){
                    super.write(v); raw.write(v);
                }
                @Override public synchronized void write(byte[] a,int off,int len){
                    super.write(a,off,len); raw.write(a,off,len);
                }
            }
            """;
    }

    // Only one page is laid out by Swing. Long logs stay on disk until the next run or close.
    static final class Log implements AutoCloseable {
        static final int PAGE=49152;
        private Path file;
        private long size;
        private String small="";
        void collect(Path src)throws IOException {
            close();
            if(!Files.isRegularFile(src,LinkOption.NOFOLLOW_LINKS))return;
            long bytes=Files.size(src);
            if(bytes>PAGE){
                file=Files.createTempFile("ALG-console-", ".log");
                try{Files.move(src,file,StandardCopyOption.REPLACE_EXISTING);}
                catch(IOException e){close();throw e;}
            }else small=new String(Files.readAllBytes(src),StandardCharsets.UTF_8);
            size=bytes;
        }
        int pages(){return (int)Math.max(1,(size+PAGE-1)/PAGE);}
        boolean empty(){return size==0;}
        private long boundary(RandomAccessFile f,long pos)throws IOException{
            if(pos<=0||pos>=size)return Math.min(size,pos);
            f.seek(pos-1);
            int previous=f.read(),value=f.read();
            if(previous=='\r'&&value=='\n')return pos+1;
            while((value&0xc0)==0x80&&pos<size){pos++;value=f.read();}
            return pos;
        }
        String page(int index)throws IOException{
            if(file==null)return small;
            try(var f=new RandomAccessFile(file.toFile(),"r")){
                long from=boundary(f,(long)index*PAGE),to=boundary(f,(index+1L)*PAGE);
                byte[] bytes=new byte[(int)(to-from)];
                f.seek(from);f.readFully(bytes);
                return new String(bytes,StandardCharsets.UTF_8);
            }
        }
        public void close(){
            if(file!=null)try{Files.deleteIfExists(file);}catch(IOException e){file.toFile().deleteOnExit();}
            file=null;size=0;small="";
        }
    }

    final JTextArea area=text("",14,true,false);
    final JLabel mark=label("",12,false,GRAY);
    final JButton prev=button("上一页",()->showPage(index()-1),0);
    final JButton next=button("下一页",()->showPage(index()+1),0);
    final JPanel bar=box(new BorderLayout(),PALE);
    private Log log;
    private int at;
    int index(){return at;}
    RawConsole(){
        super(new BorderLayout());
        var buttons=row(PALE);
        for(var b:new JButton[]{prev,next}){
            b.setFont(font(12,false));b.setBorder(pad(3,8,4,8));buttons.add(b);
        }
        mark.setBorder(pad(3,10,3,6));bar.add(mark);bar.add(buttons,BorderLayout.EAST);
        add(bar,BorderLayout.NORTH);add(scroll(area));
        area.setBorder(pad(8,12,8,12));
        area.getAccessibleContext().setAccessibleName("完整控制台");
        clear("运行后在这里查看 System.out 和 System.err 的打印内容。");
    }
    void clear(String tip){
        log=null;at=0;area.setText("");mark.setText(tip);
        bar.setVisible(true);prev.setVisible(false);next.setVisible(false);
    }
    void display(Log value){
        if(value.empty()){clear("本次运行没有打印内容。");return;}
        log=value;
        boolean many=value.pages()>1;
        bar.setVisible(many);prev.setVisible(many);next.setVisible(many);
        showPage(0);
    }
    void showPage(int n){
        if(log==null||n<0||n>=log.pages())return;
        try{
            String s=log.page(n);
            area.setText(s.replace("\r\n","\n"));
            area.setCaretPosition(0);at=n;
            mark.setText("第 "+(n+1)+" / "+log.pages()+" 页");
            prev.setEnabled(n>0);next.setEnabled(n+1<log.pages());
        }catch(IOException e){clear("读取本次打印内容失败，请重新运行。");}
    }
}
