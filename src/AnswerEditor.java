import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;
import javax.swing.event.*;

/** Build in a disposable directory; only a deliberate Run starts learner code. */
final class AnswerEditor extends Ui {
    private final JFrame frame;
    private final RawConsole prints=new RawConsole();
    private final JTabbedPane outputTabs=new JTabbedPane();
    private final Engine.Task task;
    private final Path dir;
    private final boolean exam;
    private final JavaPad code;
    private final JTextArea console=text("",14,true,false);
    private final JLabel status=label("",13,false,GRAY);
    private final JButton save=button("保存  Ctrl+S",this::save,0);
    private final JButton run=button("保存并运行  F5",this::run,1);
    private final JButton back;
    private final JCheckBox formatSave=new JCheckBox("Ctrl+S 保存时格式化整个作答区");
    private final RunJob job=new RunJob();
    private String disk;
    private int start,end,firstLine;
    private boolean busy,ran,dirty;
    private final JLabel elapsed=label("",14,true,BLUE);

    static void open(Component owner,Engine.Task q,Path d,java.util.function.Supplier<String> clock,
                     java.util.function.Consumer<Boolean> onReturn) {
        Window parent=SwingUtilities.getWindowAncestor(owner);
        boolean restore=parent!=null&&parent.isEnabled();
        try{
            var ui=new AnswerEditor(owner,q,d,clock);
            // A native frame has the standard maximize, restore and snap operations.
            // Keep the current question locked until closing the editor.
            ui.frame.addWindowListener(new WindowAdapter(){
                @Override public void windowClosed(WindowEvent e){
                    if(restore&&parent.isDisplayable()){
                        parent.setEnabled(true);
                        parent.toFront();
                    }
                    onReturn.accept(ui.ran);
                }
            });
            if(restore)parent.setEnabled(false);
            ui.frame.setVisible(true);
        }catch(Exception e){
            if(restore)parent.setEnabled(true);
            JOptionPane.showMessageDialog(owner,e.getMessage(),"无法打开作答区",JOptionPane.ERROR_MESSAGE);
        }
    }
    private AnswerEditor(Component owner,Engine.Task q,Path d,java.util.function.Supplier<String> clock)throws IOException{
        super(new BorderLayout(0,0));
        task=q;dir=d.toAbsolutePath();exam=clock!=null;
        disk=Files.readString(dir.resolve("Test.java"));
        String normalized=Engine.markers(disk);
        Engine.extract(normalized);
        if(!Engine.outer(normalized).equals(Engine.outer(q.template())))
            throw new IOException("框架已修改。请先在本题目录备份 Test.java，再恢复本题。");
        // Match formatted markers without changing text outside the editable block.
        var begin=java.util.regex.Pattern.compile("/\\*{10}\\h*Begin\\h*\\*{10}/").matcher(disk);
        var finish=java.util.regex.Pattern.compile("/\\*{10}\\h*End\\h*\\*{10}/").matcher(disk);
        if(!begin.find()||!finish.find()) throw new IOException("找不到作答区标记。");
        start=begin.end();end=finish.start();
        firstLine=(int)disk.substring(0,start).chars().filter(x->x=='\n').count()+2;
        var ownerWindow=SwingUtilities.getWindowAncestor(owner);
        frame=new JFrame("ALG   |   "+q.code()+"   "+q.name(),owner.getGraphicsConfiguration());
        Window top=ownerWindow;
        while(top!=null&&top.getOwner()!=null)top=top.getOwner();
        if(top!=null)frame.setIconImages(top.getIconImages());
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){close();}});
        var header=box(new BorderLayout(10,0),PALE);header.setBorder(pad(10,15,10,12));
        var desc=box(new GridLayout(2,1,0,4),PALE);
        desc.add(label(q.code()+"   "+q.name(),18,true,INK));
        desc.add(label(q.classAndMethod()?"补全 Vertex 类和 buildGraph 方法。框架提供 Edge 类。":q.data()[6].equals("body")?"只填写方法体，保留返回语句。":"填写完整方法，包含声明。框架和测试由系统提供。",13,false,GRAY));
        header.add(desc);
        back=button("返回",this::close,0);
        var tools=box(new FlowLayout(FlowLayout.RIGHT,7,0),PALE);
        tools.add(elapsed);tools.add(save);tools.add(run);tools.add(back);
        header.add(tools,BorderLayout.EAST);add(header,BorderLayout.NORTH);
        String body=disk.substring(start,end).replace("\r\n","\n").replaceFirst("^\\n","").stripTrailing().stripIndent();
        code=new JavaPad(task,body.equals("// TODO")?"":body,firstLine);
        var editor=scroll(code);editor.setRowHeaderView(code.gutter);
        var workspace=box(new BorderLayout(),WHITE);
        var bar=box(new BorderLayout(6,0),WHITE);bar.setBorder(pad(7,10,7,10));
        bar.add(label("Test.java   /   作答区",14,true,BLUE),BorderLayout.WEST);
        bar.add(label("Tab  补全     Ctrl+Space  提示",12,false,GRAY),BorderLayout.EAST);
        var editorTop=box(new BorderLayout(),WHITE);
        editorTop.add(bar,BorderLayout.NORTH);editorTop.add(code.search);
        workspace.add(editorTop,BorderLayout.NORTH);workspace.add(editor);
        var info=box(new BorderLayout(6,0),PALE);info.setBorder(pad(5,10,5,10));
        code.feedback.setForeground(BAD);
        info.add(code.feedback);info.add(code.position,BorderLayout.EAST);
        workspace.add(info,BorderLayout.SOUTH);
        code.getDocument().addDocumentListener(new DocumentListener(){
            public void changedUpdate(DocumentEvent e){}
            public void insertUpdate(DocumentEvent e){change();}
            public void removeUpdate(DocumentEvent e){change();}
            void change(){dirty=true;ran=false;back.setText("返回");status.setText("未保存    ·    Ctrl+S 保存，F5 运行");}
        });
        bind("control S",this::save);
        bind("F5",()->{if(!busy)run();});
        var notes=new JTabbedPane();
        notes.setFont(font(14,false));
        String template=q.template();
        String prompt=template.substring(template.indexOf("【Programming"),template.indexOf("*/",template.indexOf("【Programming"))).strip();
        notes.addTab("题目要求",scroll(text(prompt,15,true,true)));
        notes.addTab("完整框架",Practice.templateView(q));
        notes.addTab("测试用例",scroll(text(Practice.caseText(q,null),15,true,true)));
        var shortcuts=box(new BorderLayout(),WHITE);
        var settings=box(new BorderLayout(0,4),PALE);
        settings.setBorder(pad(9,10,9,8));
        formatSave.setFont(font(14,true));formatSave.setForeground(BLUE);formatSave.setOpaque(false);
        formatSave.setToolTipText("仅整理当前题的可编辑代码，练习和考试共用此设置。");
        Path base=dir.getParent().getParent();
        Path prefs=(exam?base.getParent().getParent():base).resolve("editor.properties");
        Properties config=new Properties();
        if(Files.isRegularFile(prefs)){
            try(var in=Files.newInputStream(prefs)){config.load(in);}
            catch(IOException|IllegalArgumentException ignored){config.clear();}
        }
        formatSave.setSelected(Boolean.parseBoolean(config.getProperty("formatOnSave","false")));
        formatSave.addActionListener(e->{
            boolean on=formatSave.isSelected();
            config.setProperty("formatOnSave",Boolean.toString(on));
            try{
                PracticeFiles.store(prefs,config);
                status.setText("保存时自动格式化已"+(on?"开启":"关闭")+"    ·    练习与考试共用");
            }catch(IOException ex){
                formatSave.setSelected(!on);
                status.setText("无法保存设置，已恢复原选项。");
            }
            code.requestFocusInWindow();
        });
        settings.add(formatSave);
        settings.add(label("整理缩进、空格和换行，保留题目框架。",12,false,GRAY),BorderLayout.SOUTH);
        shortcuts.add(settings,BorderLayout.NORTH);
        shortcuts.add(scroll(text(Engine.resource("shortcuts.txt"),15,false,true)));
        notes.addTab("快捷键",shortcuts);
        outputTabs.setFont(font(13,false));
        outputTabs.addTab("示例输出",scroll(console));
        outputTabs.addTab("完整控制台",prints);
        outputTabs.setToolTipTextAt(1,"只显示本次运行中 System.out 和 System.err 实际打印的内容");
        outputTabs.setMinimumSize(new Dimension(150,75));
        var vertical=new JSplitPane(JSplitPane.VERTICAL_SPLIT,workspace,outputTabs);
        workspace.setMinimumSize(new Dimension(280,155));
        vertical.setResizeWeight(.73);vertical.setBorder(null);
        var split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,notes,vertical);
        split.setResizeWeight(.36);split.setBorder(null);
        notes.setMinimumSize(new Dimension(160,80));vertical.setMinimumSize(new Dimension(320,100));
        add(split);
        var footer=box(new BorderLayout(6,0),PALE);footer.setBorder(pad(9,15,9,15));
        status.setText("仅编辑 Begin 和 End 之间的内容。行号与保存后的 Test.java 一致。");
        footer.add(status);add(footer,BorderLayout.SOUTH);
        console.setText("运行输出\n\nF5 只在本机编译并运行你填写的 Java 代码。请仅运行可信代码。"+
            (exam?"\n交卷后显示分数。":"\n“完整控制台”仅显示程序打印内容。全部测试结果写入 output.dat。"));
        frame.setContentPane(this);
        GraphicsConfiguration gc=frame.getGraphicsConfiguration();
        Rectangle area=gc.getBounds();
        Insets insets=Toolkit.getDefaultToolkit().getScreenInsets(gc);
        area.width-=insets.left+insets.right;area.height-=insets.top+insets.bottom;
        frame.setSize(Math.min(1210,area.width),Math.min(820,area.height));
        frame.setMinimumSize(new Dimension(Math.min(910,area.width),Math.min(540,area.height)));
        frame.setLocationRelativeTo(owner);
        var timer=new javax.swing.Timer(500,e->elapsed.setText(exam?clock.get():""));
        if(exam)timer.start();
        frame.addWindowListener(new WindowAdapter(){
            public void windowClosed(WindowEvent e){timer.stop();code.dispose();job.log.close();}
            public void windowOpened(WindowEvent e){split.setDividerLocation(.36);vertical.setDividerLocation(.72);code.requestFocusInWindow();}
        });
    }
    private void bind(String key,Runnable fn){
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key),key);
        code.getInputMap().put(KeyStroke.getKeyStroke(key),key);
        var action=new AbstractAction(){public void actionPerformed(ActionEvent e){fn.run();}};
        code.getActionMap().put(key,action);
        getActionMap().put(key,action);
    }
    private void close(){
        if(busy){status.setText("请先停止运行或等待运行结束。");return;}
        if(dirty){
            int choice=JOptionPane.showConfirmDialog(frame,"是否保存本次修改？","返回",JOptionPane.YES_NO_CANCEL_OPTION);
            if(choice==JOptionPane.YES_OPTION){if(!save())return;}
            else if(choice!=JOptionPane.NO_OPTION)return;
        }
        frame.dispose();
    }
    private boolean save(){
        code.hideHints();
        if(busy)return false;
        try{
            Path src=dir.resolve("Test.java");
            if(!Files.readString(src).equals(disk))throw new IOException("文件已在其他编辑器中更改。请复制当前作答后重新打开，避免覆盖。");
            if(formatSave.isSelected())code.reindent();
            if(dirty){
                String s=code.getText();
                String insert="\n"+(s.isBlank()?"    // TODO":s)+"\n    ";
                String next=disk.substring(0,start)+insert+disk.substring(end);
                Engine.extract(next);
                Path tmp=Files.createTempFile(dir,".answer-",".tmp");
                try{
                    Files.writeString(tmp,next);
                    try{Files.move(tmp,src,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                    catch(AtomicMoveNotSupportedException e){Files.move(tmp,src,StandardCopyOption.REPLACE_EXISTING);}
                }finally{Files.deleteIfExists(tmp);}
                end=start+insert.length();disk=next;dirty=false;
            }
            status.setText("已保存    ·    "+src);
            return true;
        }catch(Exception ex){JOptionPane.showMessageDialog(frame,ex.getMessage(),"保存失败",JOptionPane.ERROR_MESSAGE);return false;}
    }
    private void run(){
        if(busy){job.stop();return;}
        if(code.getText().isBlank()||code.getText().strip().equals("// TODO")){status.setText("请先填写代码。");return;}
        if(!save())return;
        ran=false;busy=true;job.cancel=false;save.setEnabled(false);back.setEnabled(false);code.setEditable(false);
        prints.clear("正在编译并运行…");
        run.setText("停止运行");console.setText("正在编译并运行…");status.setText("使用内置 Java 编译器，单次运行限时 20 秒。");
        new SwingWorker<String,Void>(){
            protected String doInBackground()throws Exception{return job.execute(task,dir,disk);}
            protected void done(){
                try{
                    console.setText(get());ran=true;
                    status.setText(exam?"已运行。返回试卷后可继续答题，交卷后统一评分。":"全部 "+task.cases().size()+" 组结果已写入 output.dat，点击“查看评分”核对。");
                }catch(Exception e){
                    Throwable cause=e.getCause()==null?e:e.getCause();
                    console.setText(cause.getMessage());
                    outputTabs.setSelectedIndex(0);
                    status.setText("运行未完成。请检查下方提示。");
                }
                prints.display(job.log);
                console.setCaretPosition(0);busy=false;code.setEditable(true);save.setEnabled(true);
                back.setEnabled(true);run.setText("保存并运行  F5");back.setText(ran&&!exam?"查看评分":"返回");
            }
        }.execute();
    }
    static final class RunJob {
        final RawConsole.Log log=new RawConsole.Log();
        volatile Process process;
        volatile boolean cancel;
        void stop(){cancel=true;Process p=process;if(p!=null)p.destroyForcibly();}
        String execute(Engine.Task task,Path dir,String disk)throws Exception{
            log.close();
            dir=dir.toAbsolutePath();
            if(!Files.readString(dir.resolve("Test.java")).equals(disk))throw new IOException("文件已发生变化，请重新打开。");
            if(!Engine.outer(task.template()).equals(Engine.outer(disk))||!task.cases().equals(Files.readAllLines(dir.resolve("input.dat"))))
                throw new IOException("项目框架或测试文件已更改，请检查本题目录。");
            Path temp=Files.createTempDirectory("JavaPractice-");
            try{
                Files.deleteIfExists(dir.resolve("output.check"));
                Path bin=Path.of(System.getProperty("java.home"),"bin");
                Files.writeString(temp.resolve("Test.java"),RawConsole.instrument(disk));
                var compiler=new ProcessBuilder(bin.resolve("javac.exe").toString(),"-J-Dfile.encoding=UTF-8","-J-Dstderr.encoding=UTF-8",
                    "-proc:none","-encoding","UTF-8","-classpath",temp.toString(),"-d",temp.toString(),temp.resolve("Test.java").toString());
                launch(compiler,temp,temp.resolve("compile.log"),"编译失败");
                if(!Files.readString(dir.resolve("Test.java")).equals(disk))throw new IOException("编译期间源码已更改，请重新打开。");
                var java=new ProcessBuilder(bin.resolve("java.exe").toString(),"-Dalg.editor.prints="+temp.resolve("prints.log"),"-Xmx128m","-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","-Dstderr.encoding=UTF-8","-cp",temp.toString(),"Test");
                String out=launch(java,dir,temp.resolve("run.log"),"运行失败");
                if(!Engine.verify(task,dir).equals(disk))throw new IOException("运行时文件已更改，请重新打开。");
                return out;
            }finally{
                try{log.collect(temp.resolve("prints.log"));}
                finally{PracticeFiles.discard(temp);}
            }
        }
        private String launch(ProcessBuilder builder,Path dir,Path log,String error)throws Exception{
            if(cancel)throw new IOException("已停止运行。");
            builder.directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
            builder.environment().keySet().removeIf(k->Set.of("JAVA_TOOL_OPTIONS","_JAVA_OPTIONS","JDK_JAVA_OPTIONS","JDK_JAVAC_OPTIONS").contains(k.toUpperCase(Locale.ROOT)));
            Process p=builder.start();process=p;
            try{
                p.getOutputStream().close();
                if(cancel)throw new IOException("已停止运行。");
                if(!p.waitFor(20,TimeUnit.SECONDS))throw new IOException("运行超时，已停止。请检查循环或递归终止条件。");
                if(cancel)throw new IOException("已停止运行。");
                try(var in=Files.newInputStream(log)){
                    String out=new String(in.readNBytes(64000),StandardCharsets.UTF_8);
                    if(p.exitValue()!=0)throw new IOException(error+"\n"+out);
                    return out;
                }
            }finally{if(p.isAlive())p.destroyForcibly().waitFor();process=null;}
        }
    }
}
