import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.text.*;

public class Practice extends JPanel {
    static final Color BLUE=c(0x2468AC),BAR=c(0x357FC2),HOVER=c(0xE5F1FE),INK=c(0x172838),GRAY=c(0x526678),
        LINE=c(0xC9D5E0),PALE=c(0xF2F6FA),WHITE=Color.WHITE,OK=c(0x117151),BAD=c(0xB33A26);
    static Color c(int rgb){return new Color(rgb);}
    static final String SANS="Microsoft YaHei UI";
    static Font font(int size,boolean bold){return new Font(SANS,bold?1:0,size);}
    static Font readable(String s,int sz,boolean bold) {
        Font f=font(sz,bold);return f.canDisplayUpTo(s)<0?f:new Font(Font.DIALOG,bold?1:0,sz);
    }
    static String num(double x){return String.format(Locale.ROOT,"%.2f",x);}
    static Border pad(int t,int l,int b,int r){return new EmptyBorder(t,l,b,r);}
    static JPanel box(LayoutManager layout,Color bg){JPanel p=new JPanel(layout);p.setBackground(bg);return p;}
    static JPanel row(Color bg){return box(new FlowLayout(FlowLayout.LEFT,6,0),bg);}
    static JLabel label(String s,int sz,boolean bold,Color col){
        JLabel x=new JLabel(s);x.setFont(readable(s,sz,bold));x.setForeground(col);return x;
    }
    static JButton button(String name,Runnable action,int kind){
        JButton b=new JButton(name);
        b.setFont(font(14,kind==1));b.setFocusable(true);b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setForeground(kind==0?BLUE:WHITE);b.setOpaque(true);
        b.setContentAreaFilled(false);b.setOpaque(true);
        Color bg=kind==0?WHITE:kind==1?BLUE:BAR;
        b.setBackground(bg);
        Border inner=pad(6,13,7,13);
        b.setBorder(kind==0?new CompoundBorder(new LineBorder(c(0xACC4DB)),inner):pad(7,15,8,15));
        b.getModel().addChangeListener(e->{if(b.isEnabled())b.setBackground(b.getModel().isRollover()||b.isFocusOwner()?(kind==0?HOVER:bg.darker()):bg);});
        b.addActionListener(e->action.run());
        return b;
    }
    static JScrollPane scroll(JComponent item){
        JScrollPane sc=new JScrollPane(item);sc.setBorder(null);sc.getViewport().setBackground(WHITE);
        sc.getVerticalScrollBar().setUnitIncrement(23);sc.getHorizontalScrollBar().setUnitIncrement(24);
        return sc;
    }
    static JTextArea text(String s,int size,boolean mono,boolean wrap){
        JTextArea a=new JTextArea(s);
        a.setEditable(false);a.setLineWrap(wrap);a.setWrapStyleWord(false);
        a.setFont(mono?new Font(Font.MONOSPACED,Font.PLAIN,size):readable(s,size,false));
        a.setForeground(INK);a.setBackground(WHITE);a.setSelectionColor(c(0xC9E2FA));
        a.setBorder(pad(16,22,20,20));a.setCaretPosition(0);a.setTabSize(4);
        return a;
    }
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
    final Path home;
    final Properties state=new Properties();
    final HashMap<String,Engine.Grade> grades=new HashMap<>();
    final DefaultListModel<Engine.Task> visible=new DefaultListModel<>();
    final JList<Engine.Task> list=new JList<>(visible);
    final JComboBox<String> topics=new JComboBox<>(),filter=new JComboBox<>(new String[]{"全部状态","未作答","待复习","已完成"});
    final JTextField search=new JTextField();
    final JPanel main=box(new BorderLayout(),WHITE),pane=box(new BorderLayout(),WHITE),tabs=row(BAR),actions=row(WHITE),modebar=box(new GridLayout(1,2,1,0),LINE);
    final JLabel title=label("",18,true,INK),sub=label("",13,false,GRAY),progress=label("",13,false,GRAY),status=label("",13,false,GRAY);
    final JButton retry=button("重练本题",this::retry,0);
    final JButton prev=button("上一题",()->move(-1),0),next=button("下一题",()->move(1),0);
    Engine.Task current;
    boolean program=true,changing,loading;
    int page=0,pick=-1;
    String message="";
    static final String CAUTION="模拟评分仅用于练习，不代表真实考试算法或分数。";
    Practice(Path base){
        super(new BorderLayout());home=base;
        try(var in=Files.newInputStream(home.resolve("progress.properties"))){state.load(in);}
        catch(NoSuchFileException ignore){}catch(Exception ex){message="无法读取历史进度";}
        setPreferredSize(new Dimension(1230,800));setBackground(WHITE);
        JPanel side=box(new BorderLayout(),WHITE);
        side.setPreferredSize(new Dimension(274,10));side.setBorder(new MatteBorder(0,0,0,1,LINE));
        JPanel head=box(new BorderLayout(12,0),WHITE);head.setBorder(pad(15,15,14,5));
        head.add(avatar(),BorderLayout.WEST);
        JPanel intro=box(new GridLayout(2,1),WHITE);
        intro.add(label("Java 机考练习",18,true,BLUE));intro.add(progress);head.add(intro);
        JPanel tools=box(new BorderLayout(0,7),PALE);tools.setBorder(pad(10,11,10,11));
        JPanel filters=box(new BorderLayout(5,0),PALE);filters.add(topics);filters.add(filter,BorderLayout.EAST);
        tools.add(filters,BorderLayout.NORTH);
        JPanel sr=box(new BorderLayout(6,0),PALE);sr.add(label("搜索",13,false,GRAY),BorderLayout.WEST);
        search.setPreferredSize(new Dimension(140,29));search.setToolTipText("输入题号或标题，清空可显示全部");
        sr.add(search);tools.add(sr);
        JPanel navTop=box(new BorderLayout(),WHITE);
        navTop.add(head,BorderLayout.NORTH);navTop.add(modebar);navTop.add(tools,BorderLayout.SOUTH);
        side.add(navTop,BorderLayout.NORTH);
        list.setFixedCellHeight(37);list.setFixedCellWidth(245);list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((l,q,i,selected,focused)->{
            Color bg=selected?BAR:WHITE;

            int f=flag(q);String v=f==0?"":q.program()?state.getProperty(q.id(),""):f==1?"错":"对";
            JLabel r=new JLabel(){
                protected void paintComponent(Graphics raw){
                    Graphics2D g=(Graphics2D)raw.create();
                    g.setColor(bg);g.fillRect(0,0,getWidth(),getHeight());
                    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    int y=getHeight()/2+5;
                    g.setFont(font(13,true));g.setColor(selected?WHITE:GRAY);g.drawString(q.id(),12,y);
                    g.setColor(selected?WHITE:INK);g.setFont(font(14,false));
                    if(g.getFontMetrics().stringWidth(q.name())>getWidth()-99)g.setFont(font(13,false));
                    g.drawString(q.name(),51,y);
                    g.setColor(selected?WHITE:f==1?BAD:OK);g.setFont(font(12,true));
                    g.drawString(v,getWidth()-10-g.getFontMetrics().stringWidth(v),y);
                    g.dispose();
                }
            };
            r.getAccessibleContext().setAccessibleName(q.toString()+" "+v);
            r.setToolTipText(q.topic()+"  /  "+q.name());return r;
        });
        side.add(scroll(list));JPanel utility=box(new GridLayout(1,2,6,0),PALE);utility.setBorder(pad(10,10,10,10));
        utility.add(button("使用说明",this::help,0));utility.add(button("随机一题",this::random,0));side.add(utility,BorderLayout.SOUTH);add(side,BorderLayout.WEST);
        JPanel heading=box(new BorderLayout(10,0),WHITE);heading.setBorder(pad(13,19,13,12));
        JPanel words=box(new GridLayout(2,1,0,2),WHITE);words.add(title);words.add(sub);heading.add(words);
        JPanel center=box(new GridBagLayout(),WHITE);center.add(actions);heading.add(center,BorderLayout.EAST);
        JPanel top=box(new BorderLayout(),BAR);top.add(heading);top.add(tabs,BorderLayout.SOUTH);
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
    Path dir(Engine.Task q){return home.resolve("projects").resolve(q.id());}
    void save(){
        try{
            Path part=home.resolve("progress.tmp");
            try(var out=Files.newOutputStream(part)){state.store(out,"Local practice");}
            Files.move(part,home.resolve("progress.properties"),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception x){status.setText("进度未保存，目录无法写入。");}
    }
    int flag(Engine.Task q){
        String s=state.getProperty(q.id());
        if(s==null)return 0;
        return (q.program()?s.equals("10.00"):s.equals(q.data()[8]))?2:1;
    }
    void stats(){
        var bank=program?programs:choices;
        long n=bank.stream().filter(q->flag(q)>0).count(),pass=bank.stream().filter(q->flag(q)==2).count();
        progress.setText("已答 "+n+" / "+bank.size()+"    "+(program?"满分 ":"正确 ")+pass);
        list.repaint();
    }
    void mode(boolean coding){
        changing=true;program=coding;modebar.removeAll();
        modebar.add(button("编程题  "+programs.size(),()->mode(true),program?1:0));
        modebar.add(button("单选题  "+choices.size(),()->mode(false),!program?1:0));
        topics.removeAllItems();topics.addItem("全部章节");
        (program?programs:choices).stream().map(Engine.Task::topic).distinct().forEach(topics::addItem);
        filter.setSelectedIndex(0);search.setText("");
        String id=state.getProperty(program?"lastP":"lastQ","");
        current=(program?programs:choices).stream().filter(q->q.id().equals(id)).findFirst().orElse(null);
        changing=false;refresh();
    }
    void refresh(){
        if(changing)return;
        changing=true;visible.clear();String term=search.getText().strip().toLowerCase(Locale.ROOT);
        for(var q:(program?programs:choices)){
            if(topics.getSelectedIndex()>0&&!q.topic().equals(topics.getSelectedItem()))continue;
            if(filter.getSelectedIndex()>0&&flag(q)!=filter.getSelectedIndex()-1)continue;
            if(!q.toString().toLowerCase(Locale.ROOT).contains(term))continue;
            visible.addElement(q);
        }
        int i=Math.max(0,visible.indexOf(current));
        if(!visible.isEmpty()){list.setSelectedIndex(i);list.ensureIndexIsVisible(i);}
        changing=false;
        select(list.getSelectedValue());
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
    void render(){
        var q=current;retry.setVisible(program&&q!=null);retry.setEnabled(!loading);stats();tabs.removeAll();pane.removeAll();actions.removeAll();
        int i=list.getSelectedIndex();prev.setEnabled(i>0);next.setEnabled(i>=0&&i+1<visible.size());
        if(q==null){
            title.setText("没有符合条件的试题");sub.setText("请更换筛选条件或清空搜索内容");status.setText("");
            revalidate();repaint();return;
        }
        title.setText(q.id()+"   "+q.name());
        sub.setText(q.topic()+"     /     "+(program?(q.data()[6].equals("body")?"完整方法体":"完整方法")+"    10 分":"单项选择    1 分"));
        String[] names=program?new String[]{"试题要求","评分报告","测试用例","参考答案与解析"}:new String[]{"试题要求","参考答案与解析"};
        for(int k=0;k<names.length;k++){
            int ix=k;JButton b=button(names[k],()->tab(ix),page==k?1:2);tabs.add(b);
        }
        if(program){
            actions.add(button("本题目录",this::folder,0));actions.add(button("在 VS Code 打开",this::editor,0));
            JButton go=button(loading?"评分中…":"读取结果并评分",this::grade,1);go.setEnabled(!loading);actions.add(go);
            status.setText(page==0?"在 Begin 和 End 之间作答，保存并运行 Test.main。":CAUTION);
            if(page==0){
                String s=q.template();
                JTextArea a=text(s,16,true,true);
                try{a.getHighlighter().addHighlight(s.indexOf(Engine.BEGIN),s.indexOf(Engine.END)+Engine.END.length(),
                            new DefaultHighlighter.DefaultHighlightPainter(c(0xEAF4FF)));}catch(Exception ignored){}
                pane.add(scroll(a));
            }else if(page==1)report(q);
            else if(page==2)cases(q);
            else solution(q);
        }else{
            status.setText("选择一个选项后提交。左侧显示最近一次成绩，选择“待复习”可筛出错题。");
            quiz(q);
        }
        if(!message.isEmpty()){status.setText(message);message="";}
        revalidate();repaint();
    }
    void folder(){
        try{Desktop.getDesktop().open(dir(current).toFile());}catch(Exception x){alert("项目位置\n"+dir(current));}
    }
    void alert(String s){JOptionPane.showMessageDialog(this,s,"Java 机考练习",JOptionPane.INFORMATION_MESSAGE);}
    void editor(){
        var d=dir(current);
        try{
            var paths=new ArrayList<Path>();
            for(String part:System.getenv().getOrDefault("PATH","").split(File.pathSeparator)){
                if(part.isBlank())continue;
                Path p=Path.of(part.replace("\"","")).toAbsolutePath();
                if(Files.isRegularFile(p.resolve("code.cmd")))paths.add(p.resolve("../Code.exe").normalize());
            }
            for(String root:List.of(System.getenv().getOrDefault("LOCALAPPDATA","")+"/Programs","C:/Program Files"))
                paths.add(Path.of(root,"Microsoft VS Code","Code.exe"));
            for(Path p:paths)if(Files.isRegularFile(p)){
                new ProcessBuilder(p.toString(),"-n",d.toString(),d.resolve("Test.java").toString()).directory(d.toFile()).start();
                status.setText("已请求打开 "+current.id()+"。在 Test.java 中补全后保存，再点 main 上方的 Run。");return;
            }
            throw new IOException("找不到 Code.exe");
        }catch(Exception x){alert("未能自动打开 VS Code。请在 VS Code 中选择“打开文件夹”\n"+d+"\n"+x.getMessage());}
    }
    void help(){
        JDialog d=new JDialog(SwingUtilities.getWindowAncestor(this),"使用说明与评分方法",Dialog.ModalityType.APPLICATION_MODAL);
        d.add(scroll(text(Engine.resource("guide.txt"),15,false,true)));
        d.setSize(760,570);d.setLocationRelativeTo(this);d.setVisible(true);
    }

    void retry(){
        var q=current;
        if(q==null||!q.program()||loading)return;
        int confirm=JOptionPane.showConfirmDialog(this,
            "请先在 VS Code 中保存本题并关闭相应编辑窗口。\n"+
            "继续后将备份本题已保存的源码、数据和结果，恢复空白项目，并清除本题成绩。\n"+
            "备份保存在 backups 文件夹，未保存的编辑不会备份。","重练 "+q.id(),
            JOptionPane.OK_CANCEL_OPTION,JOptionPane.QUESTION_MESSAGE);
        if(confirm!=JOptionPane.OK_OPTION)return;
        try{
            Path dest=home.resolve("backups").resolve(q.id()+"-"+System.currentTimeMillis());
            reset(q,dest);
            alert("已恢复 "+q.id()+"，原作答备份在\n"+dest);
        }catch(Exception x){alert("重练未完成，请检查文件占用和写入权限。\n"+x.getMessage());}
    }
    void reset(Engine.Task q,Path dest)throws Exception {
        Path d=dir(q);Files.createDirectories(d);Files.createDirectories(dest);
        for(String f:List.of("Test.java","input.dat","output.dat","output.check")){
            Path original=d.resolve(f);
            if(Files.isSymbolicLink(original))throw new IOException("不能重置符号链接");
            if(Files.isRegularFile(original))Files.copy(original,dest.resolve(f+".txt"));
        }
        Files.deleteIfExists(d.resolve("output.check"));
        Files.deleteIfExists(d.resolve("output.dat"));
        Files.writeString(d.resolve("Test.java"),q.template());
        Files.writeString(d.resolve("input.dat"),q.get("input.dat"));
        grades.remove(q.id());state.remove(q.id());state.remove(q.id()+".stamp");save();tab(0);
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
    String show(String s){return s.isEmpty()?"（空行）":s;}
    void cases(Engine.Task q){
        var in=q.cases();var out=q.expected();var g=active(q);
        pane.add(info("测试用例    "+in.size()+" 组      /      每组对应 input.dat 和 output.dat 的一行"),BorderLayout.NORTH);
        var b=new StringBuilder();
        for(int i=0;i<in.size();i++){
            b.append("【测试点 ").append(i+1).append("】");
            if(g!=null)b.append(out.get(i).equals(g.got().get(i))?"  通过":"  未通过");
            b.append("\n输入    ").append(in.get(i)).append("\n预期    ").append(show(out.get(i)));
            if(g!=null)b.append("\n实际    ").append(show(g.got().get(i)));
            b.append("\n\n");
        }
        pane.add(scroll(text(b.toString(),16,true,true)));
    }
    void report(Engine.Task q){
        Engine.Grade g=active(q);
        if(g==null){
            String last=state.getProperty(q.id());
            pane.add(info(last==null?"本题尚未评分":"本题文件有变化，请重新运行并评分。上次得分为 "+last+" / 10"),BorderLayout.NORTH);
            pane.add(scroll(text("1.  点击右上角“在 VS Code 打开”，只补全 Test.java 中的指定区域。\n\n2.  按 Ctrl+S，点击 Test.main 上方的 Run，等待 Result file 提示。\n\n3.  回到此窗口点击“读取结果并评分”。\n\n本题结果文件\n"+dir(q).resolve("output.dat"),16,false,true)));return;
        }
        var ex=q.expected();int n=ex.size();
        JPanel scores=box(new GridLayout(1,3),PALE);scores.setBorder(pad(15,18,15,12));
        scores.add(label("结果分    "+num(g.result())+" / "+(10-q.weight()),17,true,g.passed()==n?OK:BAD));
        scores.add(label("代码相似度分    "+num(g.style())+" / "+q.weight(),17,true,BLUE));
        scores.add(label("总分    "+num(g.total())+" / 10",18,true,INK));
        pane.add(scores,BorderLayout.NORTH);
        StringBuilder s=new StringBuilder("【评分报告】\n\n");
        s.append("结果检测     ").append(g.passed()).append(" / ").append(n).append(" 通过    ·    按测试点等分\n");
        s.append("代码相似度   ").append(num(g.sim())).append("%    ·    参考特征命中 ").append(g.hits()).append(" / ").append(g.count()).append("\n");
        s.append("计分方法     结果占 ").append(100-10*q.weight()).append("%，代码占 ").append(q.weight()*10).append("%，两项均线性计分。\n");
        s.append("结果文件     projects/").append(q.id()).append("/output.dat\n");
        if(g.passed()!=n){
            s.append("\n【未通过的测试点】\n");
            for(int i=0;i<n;i++)if(!ex.get(i).equals(g.got().get(i)))
                s.append("\n第 ").append(i+1).append(" 组    ").append(q.cases().get(i)).append("\n预期    ").append(show(ex.get(i))).append("\n实际    ").append(show(g.got().get(i))).append("\n");
        }
        s.append("\n【考生代码】\n\n").append(g.snippet());
        s.append("\n\n【结构特征】    命中次数 / 参考次数，减号表示有缺失\n\n");
        g.details().forEach(t->s.append(t).append("\n"));
        s.append("\n结构相似不保证算法正确。参考代码与思路在单独的“参考答案与解析”页。\n").append(CAUTION);
        pane.add(scroll(text(s.toString(),16,true,true)));
    }
    void solution(Engine.Task q){
        var g=active(q);
        String s="【参考代码】\n\n"+q.answer()+"\n\n【简要解析】\n\n"+q.explanation()+"\n\n【依据】  "+q.data()[3];
        if(g!=null)s+="\n\n======================================\n\n【考生代码】\n\n"+g.snippet()+"\n\n代码相似度    "+num(g.sim())+"%       总分    "+num(g.total())+" / 10";
        pane.add(info(q.id().compareTo("P03")<=0?"模拟评分图片中的参考写法    /    测试点为本地编制":"课程练习参考写法    /    依据作业或课件整理，正式考试参考代码未知"),BorderLayout.NORTH);
        pane.add(scroll(text(s,16,true,true)));
    }
    void quiz(Engine.Task q){
        String[] d=q.data();int ans=Integer.parseInt(state.getProperty(q.id(),"-1"));
        if(page==1){
            String a="ABCD".substring(q.correct(),q.correct()+1);
            pane.add(info("正确选项    "+a+"     "+d[4+q.correct()]),BorderLayout.NORTH);
            pane.add(scroll(text("【题目】\n\n"+d[3]+"\n\n【解析】\n\n"+q.explanation()+
                (ans<0?"":"\n\n【我的答案】    "+"ABCD".charAt(ans)+"     "+d[4+ans]),17,false,true)));
            actions.add(button("返回题目",()->tab(0),0));return;
        }
        JButton submit=button("提交答案",()->{
            if(pick<0){alert("请先选择一个选项。");return;}
            state.setProperty(q.id(),""+pick);save();render();
        },1);
        if(ans<0)actions.add(submit);
        else actions.add(button("重新作答",()->{state.remove(q.id());pick=-1;save();render();},0));
        JPanel pageBox=box(new BorderLayout(),WHITE);
        JPanel block=box(new GridBagLayout(),WHITE);block.setBorder(pad(25,32,15,26));
        GridBagConstraints con=new GridBagConstraints();
        con.gridx=0;con.gridy=0;con.fill=GridBagConstraints.HORIZONTAL;con.weightx=1;con.insets=new Insets(0,0,20,0);
        block.add(label("【单项选择题】    请选择一个正确答案",15,true,BLUE),con);
        JTextArea stem=text(d[3],19,false,true);stem.setBorder(pad(3,5,10,0));stem.setRows(Math.max(2,(d[3].length()+29)/30));
        block.add(stem,withRow(con,1));
        ButtonGroup group=new ButtonGroup();
        for(int j=0;j<4;j++){
            int k=j;
            JRadioButton b=new JRadioButton("   "+"ABCD".charAt(j)+".    "+d[4+j]);
            b.setBackground(WHITE);b.setForeground(INK);b.setFont(readable(b.getText(),16,false));b.setBorder(pad(5,8,5,5));
            b.setSelected(j==(ans<0?pick:ans));group.add(b);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if(ans>=0){
                b.setFocusable(false);b.setCursor(Cursor.getDefaultCursor());
                if(j==ans){b.setBackground(ans==q.correct()?c(0xE5F5EC):c(0xFCEDEB));b.setForeground(ans==q.correct()?OK:BAD);}
                b.addActionListener(e->render());
            }else b.addActionListener(e->pick=k);
            block.add(b,withRow(con,2+j));
        }
        if(ans>=0)block.add(label(ans==q.correct()?"回答正确    1 / 1 分":"回答错误    0 / 1 分。可重新作答，或打开参考答案与解析。",16,true,ans==q.correct()?OK:BAD),withRow(con,6));
        pageBox.add(block,BorderLayout.NORTH);pane.add(scroll(pageBox));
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
    public static void main(String[] args)throws Exception{
        Path jar=Path.of(Practice.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path dir=jar.getParent();
        Path home=dir.getFileName().toString().equalsIgnoreCase("app") ? dir.getParent() : dir;
        SwingUtilities.invokeLater(()->{
            look();
            if(javax.tools.ToolProvider.getSystemJavaCompiler()==null){JOptionPane.showMessageDialog(null,"请安装完整 JDK 17 或更新版本后启动。");return;}
            JFrame frame=new JFrame("数据结构与算法    |    Java 机考练习系统");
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
        });
    }
}
