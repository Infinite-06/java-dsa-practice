import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.text.*;

public class Practice extends Ui {
    static JLabel avatar(){
        return new JLabel(new Icon(){
            public int getIconWidth(){return 54;}
            public int getIconHeight(){return 54;}
            public void paintIcon(Component x, Graphics gg,int x0,int y0){
                Graphics2D g=(Graphics2D)gg.create();g.translate(x0,y0);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(c(0xe1effb));g.fillOval(0,0,54,54);
                g.setClip(new Ellipse2D.Float(2,2,50,50));
                g.setPaint(new GradientPaint(0,8,c(0x61A9DA),30,48,BLUE));
                g.fillOval(5,31,44,38);g.fillOval(16,8,22,22);
                g.setStroke(new BasicStroke(3));g.setColor(WHITE);
                g.drawPolyline(new int[]{18,27,36},new int[]{31,41,31},3);g.dispose();
            }
        });
    }
    final List<Engine.Task> programs=Engine.tasks(true), choices=Engine.tasks(false);
    final Map<String,List<Engine.Task>> groups=Engine.groups(programs);
    final JPanel variants=row(PALE);
    final Path home;
    final Properties state=new Properties();
    final ChoiceText language=new ChoiceText(state,this::save);
    final HashMap<String,Engine.Grade> grades=new HashMap<>();
    final DefaultListModel<Engine.Task> visible=new DefaultListModel<>();
    final JList<Engine.Task> list=new JList<>(visible);
    final JComboBox<String> topics=new JComboBox<>(),filter=new JComboBox<>(new String[]{"全部状态","未作答","待复习","已完成"});
    final JTextField search=new JTextField();
    final JPanel main=box(new BorderLayout(),WHITE),pane=box(new BorderLayout(),WHITE),tabs=row(BAR),actions=row(WHITE),modebar=box(new GridLayout(1,2,1,0),LINE);
    final JLabel title=label("",18,true,INK),sub=label("",13,false,GRAY),progress=label("",13,false,GRAY),status=label("",13,false,GRAY);
    final JButton retry=button("恢复本题",this::retry,0);
    final JButton prev=button("上一题",()->move(-1),0),next=button("下一题",()->move(1),0);
    Engine.Task current;
    boolean program=true,changing,loading;
    int page=0,pick=-1;
    String message="";
    static final String RESULT_RULE="编程题须通过全部测试点才能获得结果分。只要有一组未通过，结果分就为 0。";
    static final String STYLE_RULE="相似度超过 50% 时相似度分给满，50% 及以下按实际比例计分。";
    // Swing reuses one label for measurement, tooltips and painting across all rows.
    private final class QuestionRow extends JLabel implements ListCellRenderer<Engine.Task> {
        private Engine.Task shown;
        private int offset,f;
        private boolean selected;
        private String v;
        @Override public Component getListCellRendererComponent(JList<? extends Engine.Task> l,
                Engine.Task q,int i,boolean selected,boolean focused){
            this.selected=selected;
            shown=language.view(q);
            boolean heading=i==0||(i>0&&!q.category().equals(l.getModel().getElementAt(i-1).category()));
            offset=heading?29:0;
            f=groupFlag(q);
            v=rowValue(q,f);
            setPreferredSize(new Dimension(245,37+offset));
            getAccessibleContext().setAccessibleName(shown.toString()+" "+v);
            setToolTipText(shown.number()+"  "+shown.title());
            return this;
        }
        protected void paintComponent(Graphics raw){
            Graphics2D g=(Graphics2D)raw.create();
            g.setColor(selected?BAR:WHITE);g.fillRect(0,0,getWidth(),getHeight());
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if(offset>0){
                g.setColor(PALE);g.fillRect(0,0,getWidth(),offset);
                g.setColor(BLUE);g.setFont(font(13,true));g.drawString(shown.category(),10,20);
            }
            int y=offset+23;
            g.setFont(font(13,true));g.setColor(selected?WHITE:GRAY);g.drawString(shown.number(),12,y);
            int x=Math.max(51,20+g.getFontMetrics().stringWidth(shown.number()));
            g.setColor(selected?WHITE:INK);g.setFont(font(14,false));
            if(g.getFontMetrics().stringWidth(shown.title())>getWidth()-x-45)g.setFont(font(13,false));
            g.drawString(shown.title(),x,y);
            g.setColor(selected?WHITE:f==0?GRAY:f==1?BAD:OK);g.setFont(font(12,true));
            g.drawString(v,getWidth()-10-g.getFontMetrics().stringWidth(v),y);
            g.dispose();
        }
    }

    Practice(Path base){
        super(new BorderLayout());home=base;
        try(var in=Files.newInputStream(home.resolve("progress.properties"))){state.load(in);}
        catch(NoSuchFileException ignore){}catch(Exception ex){message="无法读取历史进度";}
        setPreferredSize(new Dimension(1230,800));setBackground(WHITE);
        JPanel side=box(new BorderLayout(),WHITE);
        side.setPreferredSize(new Dimension(274,10));side.setBorder(new MatteBorder(0,0,0,1,LINE));
        JPanel head=box(new BorderLayout(12,0),WHITE);head.setBorder(pad(13,14,12,9));
        head.add(avatar(),BorderLayout.WEST);
        head.add(SidebarActions.header(progress,this::help,this::restore));
        JPanel tools=box(new BorderLayout(0,7),PALE);tools.setBorder(pad(10,11,10,11));
        JPanel filters=box(new BorderLayout(5,0),PALE);filters.add(topics);filters.add(filter,BorderLayout.EAST);
        tools.add(filters,BorderLayout.NORTH);
        JPanel sr=box(new BorderLayout(6,0),PALE);sr.add(label("搜索",13,false,GRAY),BorderLayout.WEST);
        search.setPreferredSize(new Dimension(140,29));search.setToolTipText("输入题号、标题或知识点，如 DP、链表、模拟测试");
        sr.add(search);tools.add(sr);
        JPanel navTop=box(new BorderLayout(),WHITE);
        navTop.add(head,BorderLayout.NORTH);navTop.add(modebar);navTop.add(tools,BorderLayout.SOUTH);
        side.add(navTop,BorderLayout.NORTH);
        list.setFixedCellHeight(-1);list.setFixedCellWidth(245);list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new QuestionRow());
        side.add(scroll(list));
        side.add(new SidebarActions(this::exam,this::random),BorderLayout.SOUTH);
        add(side,BorderLayout.WEST);
        JPanel heading=box(new BorderLayout(10,0),WHITE);heading.setBorder(pad(13,19,13,12));
        JPanel words=box(new GridLayout(2,1,0,2),WHITE);words.add(title);words.add(sub);heading.add(words);
        JPanel center=box(new GridBagLayout(),WHITE);center.add(actions);heading.add(center,BorderLayout.EAST);
        JPanel top=box(new BorderLayout(),BAR);top.add(heading,BorderLayout.NORTH);top.add(variants);top.add(tabs,BorderLayout.SOUTH);
        main.add(top,BorderLayout.NORTH);main.add(pane);
        JPanel bottom=box(new BorderLayout(6,0),PALE);bottom.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0,LINE),pad(8,14,8,7)));
        JPanel turn=row(PALE);turn.add(retry);turn.add(prev);turn.add(next);bottom.add(turn,BorderLayout.EAST);bottom.add(status);main.add(bottom,BorderLayout.SOUTH);
        add(main);
        list.addListSelectionListener(e->{if(!changing&&!e.getValueIsAdjusting()&&list.getSelectedValue()!=null)select(list.getSelectedValue());});
        topics.addActionListener(e->refresh());filter.addActionListener(e->refresh());
        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refresh();}
            public void removeUpdate(DocumentEvent e){refresh();}
            public void changedUpdate(DocumentEvent e){refresh();}
        });
        mode(!state.getProperty("last","P01").startsWith("Q"));
    }
    Path dir(Engine.Task q){return home.resolve("projects").resolve(q.code());}
    void save(){
        try{PracticeFiles.store(home.resolve("progress.properties"),state);}
        catch(Exception x){status.setText("进度未保存，目录无法写入。");}
    }
    void exam(){
        if(loading){alert("请等待本题评分完成。");return;}
        try { ExamPanel.open(this); }
        catch(Exception ex){alert("无法打开模拟考试。\n"+ex.getMessage());}
    }
    void restore(){
        if(loading){alert("请等待本题评分完成。");return;}
        var input=new JTextField();
        var prompt=new Object[]{
            "恢复后将清空练习进度、所有作答、测试结果、重练备份和全部模拟考试记录。",
            "projects、backups 和 exams 中的文件都会删除，随后会重建 "+programs.size()+" 个空白项目。",
            "请先关闭相关编辑窗口，将需要保留的文件复制到其他位置。",
            "此操作无法撤销。请输入“清空”后点击确定。",input};
        if(JOptionPane.showConfirmDialog(this,prompt,"清空全部练习和考试记录",JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE)!=JOptionPane.OK_OPTION)return;
        if(!input.getText().strip().equals("清空")){alert("未输入“清空”，所有作答已保留。");return;}
        try {
            Path remaining=PracticeFiles.restore(home);
            state.clear();grades.clear();message="";changing=true;topics.setSelectedIndex(0);mode(true);
            alert(remaining==null?"已恢复初始状态。":"已重建空白项目。以下旧文件未能完全清除，请检查文件占用。\n"+remaining);
        }catch(Exception ex){alert("恢复未完成，请检查文件占用和写入权限。\n"+ex.getMessage());}
    }
    int flag(Engine.Task q){
        String s=state.getProperty(q.id());
        if(s==null)return 0;
        return (q.program()?s.equals("10.00"):s.equals(q.data()[8]))?2:1;
    }
    List<Engine.Task> solutions(Engine.Task q){
        return q.program()?groups.get(q.number()):List.of(q);
    }
    int groupFlag(Engine.Task q){
        var items=solutions(q);
        if(items.size()==1)return flag(q);
        if(items.stream().anyMatch(item->flag(item)==1))return 1;
        return items.stream().allMatch(item->flag(item)==2)?2:0;
    }
    String rowValue(Engine.Task q,int f){
        if(!q.program())return f==0?"":f==1?"错":"对";
        var items=solutions(q);
        if(items.size()==1)return state.getProperty(q.id(),"");
        return items.stream().filter(v->flag(v)>0).count()+"/"+items.size();
    }
    void stats(){
        long n=0,pass=0;
        if(program){
            for(var items:groups.values()){
                int f=groupFlag(items.get(0));
                if(items.stream().anyMatch(v->flag(v)>0))n++;
                if(f==2)pass++;
            }
        }else{
            n=choices.stream().filter(q->flag(q)>0).count();
            pass=choices.stream().filter(q->flag(q)==2).count();
        }
        progress.setText("已答 "+n+" / "+(program?groups.size():choices.size())+"    "+(program?"满分 ":"正确 ")+pass);
        list.repaint();
    }
    void mode(boolean coding){
        String previous=(String)topics.getSelectedItem();
        changing=true;program=coding;modebar.removeAll();
        modebar.add(button("编程题  "+groups.size(),()->mode(true),program?1:0));
        modebar.add(button("单选题  "+choices.size(),()->mode(false),!program?1:0));
        topics.removeAllItems();topics.addItem("全部分类");
        (program?programs:choices).stream().map(Engine.Task::category).distinct().forEach(topics::addItem);
        if(program)topics.addItem("模拟测试");
        if(previous!=null)topics.setSelectedItem(previous);
        filter.setSelectedIndex(0);search.setText("");
        String id=state.getProperty(program?"lastP":"lastQ","");
        current=(program?programs:choices).stream().filter(q->q.id().equals(id)).findFirst().orElse(null);
        changing=false;refresh();
    }
    boolean matchesState(Engine.Task q){
        return switch(filter.getSelectedIndex()){
            case 1 -> flag(q)==0;
            case 2 -> flag(q)==1;
            case 3 -> groupFlag(q)==2;
            default -> true;
        };
    }
    void refresh(){
        if(changing)return;
        changing=true;visible.clear();String term=search.getText().strip().toLowerCase(Locale.ROOT);
        var seen=new HashSet<String>();
        var matches=new ArrayList<Engine.Task>();
        int i=0;
        for(var q:(program?programs:choices)){
            if(topics.getSelectedIndex()>0){
                Object group=topics.getSelectedItem();
                if("模拟测试".equals(group)?!q.sample():!q.category().equals(group))continue;
            }
            if(!matchesState(q))continue;
            String keywords=q+" "+q.topic()+(q.program()?"":" "+ChoiceText.translated(q).name()+" "+ChoiceText.translated(q).category())+(q.sample()?" 模拟测试":"")+
                    (q.category().contains("动态规划")?" DP":"")+(q.title().equals("深度优先搜索")?" DFS":"");
            if(!program&&term.matches("q[0-9]{2,3}")){
                if(!q.code().equalsIgnoreCase(term))continue;
            }else if(!keywords.toLowerCase(Locale.ROOT).contains(term))continue;
            if(!seen.add(q.number()))continue;
            if(current!=null&&current.number().equals(q.number()))i=matches.size();
            matches.add(q);
        }
        visible.addAll(matches);
        if(!visible.isEmpty()){list.setSelectedIndex(i);list.ensureIndexIsVisible(i);}
        changing=false;
        var selected=list.getSelectedValue();
        if(selected!=null&&current!=null&&current.number().equals(selected.number())&&
            matchesState(current)&&
            (term.isEmpty()||current.toString().toLowerCase(Locale.ROOT).contains(term)))selected=current;
        select(selected);
    }
    void move(int d){
        int i=list.getSelectedIndex()+d;
        if(i>=0&&i<visible.size()){list.setSelectedIndex(i);list.ensureIndexIsVisible(i);}
    }
    void random(){
        if(visible.size()<2)return;
        int i=(list.getSelectedIndex()+1+new Random().nextInt(visible.size()-1))%visible.size();
        list.setSelectedIndex(i);list.ensureIndexIsVisible(i);
    }
    void select(Engine.Task q){
        current=q;pick=-1;page=0;
        if(q!=null){
            state.setProperty("last",q.id());state.setProperty(program?"lastP":"lastQ",q.id());save();
        }
        render();
    }
    void tab(int n){page=n;render();}
    void renderVariants(Engine.Task q){
        variants.removeAll();
        var items=q==null?List.<Engine.Task>of():solutions(q);
        variants.setVisible(items.size()>1);
        if(items.size()<2)return;
        variants.setBorder(pad(6,8,6,8));
        variants.add(label("解法",14,true,GRAY));
        for(var item:items){
            String mark=state.containsKey(item.id())?state.getProperty(item.id())+" 分":"未作答";
            String name=item.variant();
            if(item.title().equals("最大子数组"))name=item==items.get(0)?"自顶向下分治":"自底向上迭代";
            JButton b=button(name+"    "+mark,()->{
                changing=true;
                visible.set(list.getSelectedIndex(),item);
                changing=false;
                select(item);
            },item==q?1:0);
            b.setToolTipText(item.code()+"    "+item.name());
            variants.add(b);
        }
    }
    void render(){
        var q=language.view(current);
        boolean en=!program&&language.english();
        renderVariants(q);
        retry.setText(q!=null&&solutions(q).size()>1?"恢复此解法":"恢复本题");
        retry.setVisible(q!=null);retry.setEnabled(!loading&&q!=null);
        stats();tabs.removeAll();pane.removeAll();actions.removeAll();
        int i=list.getSelectedIndex();prev.setEnabled(i>0);next.setEnabled(i>=0&&i+1<visible.size());
        if(q==null){
            title.setText("没有符合条件的试题");sub.setText("请更换筛选条件或清空搜索内容");status.setText("");
            revalidate();repaint();return;
        }
        title.setText(q.number()+"   "+q.title());
        sub.setText(q.category()+"     /     "+(program?(q.classAndMethod()?"类与方法":q.data()[6].equals("body")?"完整方法体":"完整方法")+"    10 分":en?"Single choice    1 point":"单项选择    1 分"));
        String[] names=program?new String[]{"试题要求","评分报告","测试用例","参考答案与解析"}:en?new String[]{"Question","Answer & explanation"}:new String[]{"试题要求","参考答案与解析"};
        for(int k=0;k<names.length;k++){
            int ix=k;JButton b=button(names[k],()->tab(ix),page==k?1:2);tabs.add(b);
        }
        if(program){
            actions.add(button("本题目录",this::folder,0));
            if(findEditor(System.getenv()).isPresent())actions.add(button("VS Code",this::editor,0));
            JButton edit=button("内置作答",()->{
                if(!loading)AnswerEditor.open(this,q,dir(q),null,ran->{if(ran&&current==q)grade();});
            },1);
            edit.setEnabled(!loading);actions.add(edit);
            JButton go=button(loading?"评分中…":"读取评分",this::grade,0);go.setEnabled(!loading);actions.add(go);
            status.setText(page==0?"点“内置作答”写代码，按 F5 编译运行，完成后查看评分。":"");
            if(page==0){
                pane.add(templateView(q));
            }else if(page==1)report(q);
            else if(page==2)cases(q);
            else solution(q);
        }else{
            actions.add(language.toggle(this::render));
            status.setText(en?"Select one option, then submit.":"选择后提交。点击“恢复本题”可清除本题作答。");
            quiz(q);
        }
        if(!message.isEmpty()){status.setText(message);message="";}
        revalidate();repaint();
    }
    static JScrollPane templateView(Engine.Task q){
        String s=q.template();
        JTextArea a=text(s,16,true,true);
        try{a.getHighlighter().addHighlight(s.indexOf(Engine.BEGIN),s.indexOf(Engine.END)+Engine.END.length(),
                new DefaultHighlighter.DefaultHighlightPainter(c(0xEAF4FF)));}catch(Exception ignored){}
        return scroll(a);
    }
    void folder(){
        try{Desktop.getDesktop().open(dir(current).toFile());}catch(Exception x){alert("项目位置\n"+dir(current));}
    }
    void alert(String s){JOptionPane.showMessageDialog(this,s,"ALG",JOptionPane.INFORMATION_MESSAGE);}
    void editor(){
        if(openEditor(this,dir(current)))status.setText("已请求打开 "+current.code()+"。在 Test.java 中补全后保存，再点 main 上方的 Run。");
    }
    // Windows preserves the spelling of environment keys (often "Path").
    // System.getenv().get("PATH") on the map can miss this entry.
    static String env(Map<String,String> variables,String name){
        for(var entry:variables.entrySet())
            if(name.equalsIgnoreCase(entry.getKey()))return entry.getValue();
        return "";
    }
    static Optional<Path> findEditor(Map<String,String> variables){
        var paths=new LinkedHashSet<Path>();
        for(String part:env(variables,"PATH").split(File.pathSeparator)){
            try{
                Path bin=Path.of(part.replace("\"","").strip());
                if(!bin.isAbsolute() || bin.getParent()==null)continue;
                if(Files.isRegularFile(bin.resolve("code.cmd")))
                    paths.add(bin.getParent().resolve("Code.exe").normalize());
            }catch(InvalidPathException ignored){} // Skip a malformed entry, keep looking.
        }
        for(String key:List.of("LOCALAPPDATA","ProgramFiles","ProgramW6432","ProgramFiles(x86)")){
            try{
                Path base=Path.of(env(variables,key));
                if(!base.isAbsolute())continue;
                if(key.equals("LOCALAPPDATA"))base=base.resolve("Programs");
                paths.add(base.resolve("Microsoft VS Code/Code.exe"));
            }catch(InvalidPathException ignored){}
        }
        return paths.stream().filter(Files::isRegularFile).findFirst();
    }
    static boolean openEditor(Component parent,Path d){
        try{
            d=d.toAbsolutePath().normalize();
            Path file=d.resolve("Test.java");
            if(!Files.isRegularFile(file))throw new IOException("本题目录缺少 Test.java。");
            Path exe=findEditor(System.getenv()).orElseThrow(()->new IOException(
                "找不到 Code.exe。请检查 VS Code 的 bin 目录是否在 Path 中。"));
            var builder=new ProcessBuilder(exe.toString(),"--new-window",d.toString(),file.toString())
                .directory(d.toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.environment().remove("ELECTRON_RUN_AS_NODE");
            Process launched=builder.start();
            Path project=d;
            launched.onExit().orTimeout(8,java.util.concurrent.TimeUnit.SECONDS).thenAccept(proc->{
                if(proc.exitValue()!=0)SwingUtilities.invokeLater(()->{
                    if(parent!=null&&parent.isShowing())editorError(parent,project,"VS Code 启动失败，退出码 "+proc.exitValue());
                });
            });
            return true;
        }catch(Exception x){editorError(parent,d,x.getMessage());return false;}
    }
    static void editorError(Component parent,Path project,String message){
        JOptionPane.showMessageDialog(parent,message+"\n请在 VS Code 中选择“文件 → 打开文件夹”，打开\n"+project,
                "未能打开 VS Code",JOptionPane.ERROR_MESSAGE);
    }
    void help(){
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(this),"使用说明与评分方法",Dialog.ModalityType.APPLICATION_MODAL);
        d.add(scroll(text(Engine.resource("guide.txt"),15,false,true)));
        d.setSize(760,570);d.setLocationRelativeTo(this);d.setVisible(true);
    }

    static boolean confirmOne(Component parent,Engine.Task q,int examNumber){
        String scope=examNumber>0?"模拟考试第 "+examNumber+" 题":"日常练习";
        String detail=q.program()?
            "请先保存并关闭本题的编辑窗口。\n将备份本题已保存的项目，恢复空白代码和测试数据，清除本题运行结果。":
            "将清除本题已选的答案，恢复为未作答。";
        String note=examNumber>0?"其他题和日常练习不受影响，考试继续计时。":"仅清除本题成绩，其他题和模拟考试记录不受影响。";
        if(!q.variant().isEmpty())note="只恢复当前解法，其他解法不受影响。\n"+note;
        String[] options={q.variant().isEmpty()?"恢复本题":"恢复此解法","取消"};
        return JOptionPane.showOptionDialog(parent,scope+"    "+q.code()+"  "+q.name()+"\n\n"+detail+"\n"+note,
            "恢复本题初始状态",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,options,options[1])==0;
    }
    void retry(){
        var q=current;
        if(q==null||loading||!confirmOne(this,q,0))return;
        try{
            Path backup=reset(q);
            if(backup!=null)alert("已恢复 "+q.code()+"，原项目备份在\n"+backup);
        }catch(Exception x){alert("本题恢复未完成，请检查文件占用和写入权限。\n"+x.getMessage());}
    }
    Path reset(Engine.Task q)throws IOException {
        if(q!=current||loading)throw new IllegalStateException("请在当前题目评分完成后操作。");
        Properties next=(Properties)state.clone();
        Path backup=PracticeFiles.restoreOne(home,q,"progress.properties",next);
        state.clear();state.putAll(next);grades.remove(q.id());
        pick=-1;page=0;
        message=q.code()+" 已恢复初始状态。";
        // Keep the same question selected when it leaves the review/completed filter.
        if(filter.getSelectedIndex()>1)filter.setSelectedIndex(0);
        else render();
        return backup;
    }
    void grade(){
        if(loading||current==null||!program)return;
        Engine.Task q=current;loading=true;render();status.setText("正在核对本次输出和 Java 语法结构…");
        new SwingWorker<Engine.Grade,Void>(){
            protected Engine.Grade doInBackground()throws Exception{return Engine.grade(q,dir(q));}
            protected void done(){
                loading=false;
                try{
                    Engine.Grade g=get();grades.put(q.id(),g);state.setProperty(q.id(),num(g.total()));
                    state.setProperty(q.id()+".stamp",g.stamp());save();
                    if(q==current)page=1;
                }catch(Exception x){
                    grades.remove(q.id());
                    Throwable cause=x.getCause()==null?x:x.getCause();
                    if(q==current)alert(cause.getMessage());
                }
                render();
            }
        }.execute();
    }
    Engine.Grade active(Engine.Task q){
        Engine.Grade g=grades.get(q.id());
        String cached=state.getProperty(q.id()+".stamp","");
        if(cached.isEmpty())return null;
        try{
            if(!cached.equals(Engine.stamp(dir(q))) || !cached.equals(Files.readString(dir(q).resolve("output.check")).strip()))return null;
            if(g==null){g=Engine.grade(q,dir(q));grades.put(q.id(),g);}
            return g;
        }catch(Exception e){return null;}
    }
    static JPanel info(String s){
        JPanel p=box(new BorderLayout(),PALE);p.setBorder(pad(11,18,11,14));p.add(label(s,14,true,BLUE));return p;
    }
    static String show(String s){return s.isEmpty()?"（空行）":s;}
    void cases(Engine.Task q){
        var in=q.cases();var g=active(q);
        pane.add(info("测试用例    "+in.size()+" 组      /      示例输出只显示第一组，评分逐行核对全部结果"),BorderLayout.NORTH);
        pane.add(scroll(text(caseText(q,g),16,true,true)));
    }
    static String caseText(Engine.Task q,Engine.Grade g){
        var in=q.cases();var out=q.expected();
        var b=new StringBuilder();
        for(int i=0;i<in.size();i++){
            b.append("【测试点 ").append(i+1).append("】");
            if(i==0)b.append("  运行示例");
            if(g!=null)b.append(out.get(i).equals(g.got().get(i))?"  通过":"  未通过");
            b.append("\n输入    ").append(in.get(i)).append("\n预期    ").append(show(out.get(i)));
            if(g!=null)b.append("\n实际    ").append(show(g.got().get(i)));
            b.append("\n\n");
        }
        return b.toString();
    }
    void report(Engine.Task q){
        Engine.Grade g=active(q);
        if(g==null){
            String last=state.getProperty(q.id());
            pane.add(info(last==null?"本题尚未评分":"本题文件有变化，请重新运行并评分。上次得分为 "+last+" / 10"),BorderLayout.NORTH);
            pane.add(scroll(text("1.  点击右上角“内置作答”，补全指定区域。\n\n2.  按 F5 保存并运行，点击“查看评分”。\n\n3.  也可以在 VS Code 中运行 Test.main，再回到此窗口点击“读取评分”。\n\n"+RESULT_RULE+"\n"+STYLE_RULE+"\n\n本题结果文件\n"+dir(q).resolve("output.dat"),16,false,true)));return;
        }
        int n=q.expected().size();
        JPanel scores=box(new GridLayout(1,3),PALE);scores.setBorder(pad(15,18,15,12));
        scores.add(label("结果分    "+num(g.result())+" / "+(10-q.weight()),17,true,g.passed()==n?OK:BAD));
        scores.add(label("代码相似度分    "+num(g.style())+" / "+q.weight(),17,true,BLUE));
        scores.add(label("总分    "+num(g.total())+" / 10",18,true,INK));
        pane.add(scores,BorderLayout.NORTH);
        pane.add(scroll(text(reportText(q,g,"projects/"),16,true,true)));
    }
    static String reportText(Engine.Task q,Engine.Grade g,String dir){
        var ex=q.expected();var inputs=q.cases();int n=ex.size();
        StringBuilder s=new StringBuilder("【评分报告】\n\n");
        s.append("结果检测     ").append(g.passed()).append(" / ").append(n).append(" 通过\n");
        s.append("代码相似度   ").append(num(g.sim())).append("%    ·    参考特征命中 ").append(g.hits()).append(" / ").append(g.count()).append("\n");
        s.append("计分方法     结果占 ").append(100-10*q.weight()).append("%，代码占 ").append(q.weight()*10).append("%。\n");
        s.append("结果分规则   ").append(RESULT_RULE).append("\n");
        s.append("相似度规则   ").append(STYLE_RULE).append("\n");
        s.append("结果文件     ").append(dir).append(q.code()).append("/output.dat\n");
        if(g.passed()!=n){
            s.append("\n【未通过的测试点】\n");
            for(int i=0;i<n;i++)if(!ex.get(i).equals(g.got().get(i)))
                s.append("\n第 ").append(i+1).append(" 组    ").append(inputs.get(i)).append("\n预期    ").append(show(ex.get(i))).append("\n实际    ").append(show(g.got().get(i))).append("\n");
        }
        s.append("\n【考生代码】\n\n").append(g.snippet());
        s.append("\n\n【结构特征】    命中次数 / 参考次数，减号表示有缺失\n\n");
        g.details().forEach(t->s.append(t).append("\n"));
        return s.toString();
    }
    static String reference(Engine.Task q){
        return "【参考代码】\n\n"+q.answer()+"\n\n【简要解析】\n\n"+q.explanation()+"\n\n【来源】  "+q.data()[3];
    }
    void solution(Engine.Task q){
        var g=active(q);
        String s=reference(q);
        if(g!=null)s+="\n\n======================================\n\n【考生代码】\n\n"+g.snippet()+"\n\n代码相似度    "+num(g.sim())+"%       总分    "+num(g.total())+" / 10";
        pane.add(scroll(text(s,16,true,true)));
    }
    void quiz(Engine.Task q){
        boolean en=language.english();
        int ans=Integer.parseInt(state.getProperty(q.id(),"-1"));
        if(page==1){
            char a="ABCD".charAt(q.correct());
            pane.add(info((en?"Correct answer    ":"正确选项    ")+a),BorderLayout.NORTH);
            String details=ChoiceText.formatOptions(q)+(en?"Explanation\n\n":"【解析】\n\n")+q.explanation()+
                (ans<0?"":(en?"\n\nYour answer    ":"\n\n【我的答案】    ")+"ABCD".charAt(ans)+"     "+q.data()[4+ans]);
            var review=text(details,17,false,true);review.setWrapStyleWord(en);
            pane.add(scroll(review));
            actions.add(button(en?"Back":"返回题目",()->tab(0),0));return;
        }
        JButton submit=button(en?"Submit":"提交答案",()->{
            if(pick<0){alert(en?"Select an option first.":"请先选择一个选项。");return;}
            state.setProperty(q.id(),""+pick);save();render();
        },1);
        if(ans<0)actions.add(submit);
        pane.add(question(q,en,ans,pick,k->{if(ans<0)pick=k;else render();}));
    }
    static JScrollPane question(Engine.Task q,boolean en,int ans,int pick,java.util.function.IntConsumer choose){
        String[] d=q.data();
        JPanel pageBox=box(new BorderLayout(),WHITE);
        JPanel block=box(new GridBagLayout(),WHITE);block.setBorder(pad(25,32,15,26));
        GridBagConstraints con=new GridBagConstraints();
        con.gridx=0;con.gridy=0;con.fill=GridBagConstraints.HORIZONTAL;con.weightx=1;con.insets=new Insets(0,0,20,0);
        block.add(label(en?"Select one answer.":"【单项选择题】    请选择一个正确答案",15,true,BLUE),con);
        JTextArea stem=text(d[3],19,false,true);stem.setBorder(pad(3,5,10,0));stem.setWrapStyleWord(en);
        stem.setRows(Math.max(2,en?(d[3].length()+46)/47:(d[3].length()+29)/30));
        block.add(stem,withRow(con,1));
        ButtonGroup group=new ButtonGroup();
        for(int j=0;j<4;j++){
            int k=j;
            JRadioButton b=new JRadioButton("   "+"ABCD".charAt(j)+".    "+d[4+j]);
            b.setBackground(WHITE);b.setForeground(INK);b.setFont(readable(b.getText(),16,false));b.setBorder(pad(5,8,5,5));
            if(b.getFontMetrics(b.getFont()).stringWidth(b.getText())>525){
                String safe=b.getText().strip().replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
                b.setText("<html><div style='width:360px'>"+safe+"</div></html>");
            }
            b.setSelected(j==(ans<0?pick:ans));group.add(b);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if(ans>=0){
                b.setFocusable(false);b.setCursor(Cursor.getDefaultCursor());
                if(j==ans){b.setBackground(ans==q.correct()?c(0xE5F5EC):c(0xFCEDEB));b.setForeground(ans==q.correct()?OK:BAD);}
            }
            b.addActionListener(e->choose.accept(k));
            block.add(b,withRow(con,2+j));
        }
        if(ans>=0)block.add(label(en?(ans==q.correct()?"Correct    1 / 1":"Incorrect    0 / 1"):ans==q.correct()?"回答正确    1 / 1 分":"回答错误    0 / 1 分。可点“恢复本题”重答，或查看解析。",16,true,ans==q.correct()?OK:BAD),withRow(con,6));
        pageBox.add(block,BorderLayout.NORTH);return scroll(pageBox);
    }
    static GridBagConstraints withRow(GridBagConstraints c,int i){c.gridy=i;return c;}
    static void look(){
        try{UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());}catch(Exception ignored){}
        for(String name:List.of("Label","Button","ComboBox","TextField","OptionPane","RadioButton","ToolTip"))
            UIManager.put(name+".font",new javax.swing.plaf.FontUIResource(font(13,false)));
        UIManager.put("ComboBox.background",WHITE);UIManager.put("ComboBox.selectionBackground",BAR);
        UIManager.put("ComboBox.selectionForeground",WHITE);
        UIManager.put("ScrollBar.width",15);
    }
    private static java.nio.channels.FileLock lock;
    public static void main(String[] args)throws Exception{
        Path jar=Path.of(Practice.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path dir=jar.getParent();
        Path home=dir.getParent();
        SwingUtilities.invokeLater(()->{
            look();
            if(javax.tools.ToolProvider.getSystemJavaCompiler()==null){JOptionPane.showMessageDialog(null,"请安装完整 JDK 17 或更新版本后启动。");return;}
            try {
                Files.createDirectories(home);
                var channel=java.nio.channels.FileChannel.open(home.resolve(".practice.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
                lock=channel.tryLock();
                if(lock==null){channel.close();JOptionPane.showMessageDialog(null,"当前目录的练习窗口已打开，请切换到已有窗口。");return;}
            }catch(IOException ex){JOptionPane.showMessageDialog(null,"无法在当前目录保存进度，请将软件放在可写目录。");return;}
            try{
                if(Files.notExists(home.resolve("projects"))){
                    Path staging=Files.createTempDirectory(home,".init-");
                    try{
                        PracticeFiles.initialize(staging.resolve("projects"));
                        Files.move(staging.resolve("projects"),home.resolve("projects"));
                    }finally{PracticeFiles.discard(staging);}
                }
                Path backup=PracticeFiles.upgrade(home);
                TemplateUpdate.refresh(home,Engine.tasks(true));
                if(backup!=null)JOptionPane.showMessageDialog(null,"题库已更新。改版题请重新练习，其他题的有效成绩已重算。\n请从练习窗口重新打开项目。\n原文件备份在\n"+backup);
            }catch(Exception e){
                JOptionPane.showMessageDialog(null,"题库升级未完成。请关闭旧项目后重试。\n"+e.getMessage());return;
            }
            JFrame frame=new JFrame("ALG");
            List<Image> icons=new ArrayList<>();
            for(int px:new int[]{16,20,24,32,40,48,64,96,128,256})
                icons.add(new ImageIcon(Practice.class.getResource("/assets/icon"+px+".png")).getImage());
            frame.setIconImages(icons);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new Practice(home));frame.pack();
            Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            frame.setMinimumSize(new Dimension(Math.min(1030,screen.width),Math.min(630,screen.height)));
            frame.setSize(Math.min(1320,screen.width),Math.min(860,screen.height));frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            Practice app=(Practice)frame.getContentPane();
            app.list.ensureIndexIsVisible(app.list.getSelectedIndex());
        });
    }
}
