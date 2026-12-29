import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;

final class ExamPanel extends Ui {
    final ExamSession exam;
    final ChoiceText language;
    final JPanel nav=box(new BorderLayout(),WHITE), main=box(new BorderLayout(),WHITE);
    final JLabel clock=label("",27,true,BLUE), progress=label("",13,false,GRAY);
    final JButton[] numbers=new JButton[ExamSession.CHOICES+ExamSession.PROGRAMS];
    final JLabel[] marks=new JLabel[ExamSession.PROGRAMS];
    final String[] states=new String[numbers.length];
    final Timer timer=new Timer(500,e->tick());
    int index,tab;
    long lastScan;
    boolean grading;

    static void open(Practice parent) throws IOException {
        var history=ExamSession.history(parent.home);
        var active=history.stream().filter(e->!e.finished()).findFirst().orElse(null);
        var reports=new JComboBox<>(history.stream().filter(ExamSession::finished).toArray(ExamSession[]::new));
        List<Object> lines=new ArrayList<>(List.of(
                "单选题    10 道 × 2 分                  编程题    8 道 × 10 分                  共 100 分",
                Practice.RESULT_RULE,
                Practice.STYLE_RULE,
                "优先抽 5 道排序性质题，不足时用其他已选题补齐。编程题按所选板块均衡抽取。",
                "同一套试卷内不重复。选择后自动保存，交卷前可修改。",
                "编程题请点击“内置作答”，按 F5 保存并运行，交卷后查看得分。",
                "只记录已用时间，关闭窗口后继续计时。手动交卷后查看成绩和解析。"," "));
        if(active!=null) lines.add("进行中    "+active.date()+"    已用时 "+active.elapsed(System.currentTimeMillis()));
        List<String> options=new ArrayList<>();
        options.add(active==null?"开始考试":"继续考试");
        if(reports.getItemCount()>0){
            lines.add("历史成绩");lines.add(reports);options.add("查看成绩");
        }
        options.add("抽题范围");
        options.add("取消");
        ExamSession session;
        while(true){
            var scope=ExamScope.load(parent.home);
            var info=new ArrayList<>(lines);
            info.add("下一场抽题范围    "+scope.summary());
            int result=JOptionPane.showOptionDialog(parent,info.toArray(),"模拟考试",JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,null,options.toArray(),options.get(0));
            if(result<0||result==options.size()-1)return;
            if(result==options.indexOf("抽题范围")){
                ExamScopePanel.open(parent,scope);
                continue;
            }
            session=result==1?(ExamSession)reports.getSelectedItem():
                    active!=null?active:ExamSession.begin(parent.home);
            break;
        }
        while(!session.finished()&&session.retiredIndex()>=0){
            int number=session.retiredIndex()+1;
            if(JOptionPane.showConfirmDialog(parent,"旧试卷第 "+number+" 题已改版或移除。继续考试会随机替换这一题。\n"+
                    "原项目保留在考试目录中，其他作答和计时不变。","继续旧试卷",JOptionPane.OK_CANCEL_OPTION)
                    !=JOptionPane.OK_OPTION)return;
            session=session.replaceRetired();
        }
        if(!session.finished()){
            try{
                if(TemplateUpdate.refresh(session.root,session.paper)!=null)
                    JOptionPane.showMessageDialog(parent,"已更新本场的测试集和框架，并保留作答。请重新运行标有“待检查”的项目。");
            }catch(Exception e){throw new IOException("更新试卷项目失败。"+e.getMessage(),e);}
        }
        Window owner=SwingUtilities.getWindowAncestor(parent);
        JDialog dialog=new JDialog(owner,"ALG    |    模拟考试    |    "+session.date(),
                Dialog.ModalityType.DOCUMENT_MODAL);
        var panel=new ExamPanel(session,parent.language);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.addWindowListener(new WindowAdapter(){
            public void windowClosing(WindowEvent e){panel.leave();}
        });
        dialog.setContentPane(panel);
        dialog.setSize(owner.getSize());dialog.setMinimumSize(owner.getMinimumSize());
        dialog.setLocationRelativeTo(owner);
        if(!session.finished()) panel.timer.start();
        try{dialog.setVisible(true);}finally{panel.timer.stop();dialog.dispose();if(!parent.program)parent.render();}
    }

    ExamPanel(ExamSession session){this(session,new ChoiceText(new java.util.Properties(),()->{}));}
    ExamPanel(ExamSession session,ChoiceText language){
        super(new BorderLayout());
        exam=session;this.language=language;
        nav.setPreferredSize(new Dimension(285,10));
        nav.setBorder(new MatteBorder(0,0,0,1,LINE));
        add(nav,BorderLayout.WEST);add(main);
        buildNav();tick();
        select(exam.finished()?-1:0);
    }

    void buildNav(){
        nav.removeAll();
        JPanel header=box(new BorderLayout(0,4),PALE);header.setBorder(pad(13,16,13,12));
        header.add(label(exam.finished()?"本场用时":"模拟考试    /    已用时间",15,true,INK),BorderLayout.NORTH);
        header.add(clock);header.add(progress,BorderLayout.SOUTH);
        nav.add(header,BorderLayout.NORTH);
        JPanel sheet=box(new BorderLayout(0,18),WHITE);sheet.setBorder(pad(15,12,15,12));
        JPanel top=box(new BorderLayout(0,10),WHITE);
        top.add(label("一、单项选择题    每题 2 分",14,true,INK),BorderLayout.NORTH);
        JPanel choices=box(new GridLayout(2,5,5,5),WHITE);top.add(choices);
        JPanel tasks=box(new BorderLayout(0,10),WHITE);
        tasks.add(label("二、编程题    每题 10 分",14,true,INK),BorderLayout.NORTH);
        JPanel programs=box(new GridLayout(8,1,0,5),WHITE);tasks.add(programs);
        for(int i=0;i<numbers.length;i++){
            int k=i;
            JButton b=new JButton();
            numbers[i]=b;
            b.setContentAreaFilled(false);b.setOpaque(true);b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e->select(k));
            b.setBorder(pad(4,3,4,3));b.setFont(font(13,false));
            b.setToolTipText(exam.paper.get(i).toString());
            if(i<ExamSession.CHOICES){b.setPreferredSize(new Dimension(42,50));choices.add(b);}
            else{
                b.setPreferredSize(new Dimension(220,36));b.setLayout(new BorderLayout(7,0));b.setBorder(pad(4,9,4,9));
                JLabel mark=label("",13,true,GRAY);
                marks[i-ExamSession.CHOICES]=mark;
                b.add(label(""+(i+1),13,true,GRAY),BorderLayout.WEST);
                b.add(label(exam.paper.get(i).name(),13,false,INK));
                b.add(mark,BorderLayout.EAST);
                programs.add(b);
            }
        }
        sheet.add(top,BorderLayout.NORTH);sheet.add(tasks);
        JPanel wrap=box(new BorderLayout(),WHITE);wrap.add(sheet,BorderLayout.NORTH);
        nav.add(scroll(wrap));
        var controls=box(new GridLayout(1,2,7,0),PALE);controls.setBorder(pad(10,10,10,10));
        controls.add(button(exam.finished()?"返回练习":"暂时离开",this::leave,0));
        controls.add(button(exam.finished()?"成绩总览":"交卷",()->{if(exam.finished())select(-1);else submit();},1));
        nav.add(controls,BorderLayout.SOUTH);
    }

    void leave(){
        if(grading)return;
        if(!exam.finished()&&JOptionPane.showConfirmDialog(this,
                "选择题已保存。请确认程序题作答已保存。\n离开期间继续计时，点击“模拟考试”可继续本场。",
                "暂时离开",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        SwingUtilities.getWindowAncestor(this).dispose();
    }
    void tick(){
        long now=System.currentTimeMillis();
        clock.setText(exam.elapsed(now));
        if(!grading && now-lastScan>=2000) scan();
    }
    void scan(){
        int answered=0,runs=0;
        for(int i=0;i<numbers.length;i++){
            var q=exam.paper.get(i);
            states[i]=exam.status(q);
            if(q.program()){if(states[i].equals("已运行"))runs++;}
            else if(exam.answer(q)>=0)answered++;
        }
        lastScan=System.currentTimeMillis();
        progress.setText(exam.finished()?"总分    "+exam.total()+" / 100":"已选 "+answered+" / 10      已运行 "+runs+" / 8");
        styleNav();
    }
    void styleNav(){
        for(int i=0;i<numbers.length;i++){
            JButton b=numbers[i];
            var q=exam.paper.get(i);
            String v=states[i];
            if(q.program()){
                marks[i-ExamSession.CHOICES].setText(v);
                b.getAccessibleContext().setAccessibleName((i+1)+" "+q.name()+" "+v);
            }else{
                String line="<html><center>"+(i+1)+"<br>"+v+"</center></html>";
                if(!line.equals(b.getText())) b.setText(line);
            }
            boolean complete=exam.finished()?Double.parseDouble(exam.score(q))==(q.program()?10:2):
                q.program()?v.equals("已运行"):exam.answer(q)>=0;
            Color bg=i==index?BLUE:complete?c(0xE5F5EC):PALE;
            b.setBackground(bg);
            b.setForeground(i==index?WHITE:complete?OK:exam.finished()||v.equals("待检查")?BAD:GRAY);
            for(Component child:b.getComponents())child.setForeground(i==index?WHITE:INK);
            if(q.program())marks[i-ExamSession.CHOICES].setForeground(b.getForeground());
        }
    }
    void select(int i){
        if(grading || (i<0&&!exam.finished()) || i>=numbers.length)return;
        index=i;tab=0;styleNav();render();
        if(i>=0)numbers[i].scrollRectToVisible(new Rectangle(numbers[i].getSize()));
    }
    void resetCurrent(){
        if(grading||exam.finished()||index<0)return;
        var q=exam.paper.get(index);
        if(!Practice.confirmOne(this,q,index+1))return;
        try{
            var backup=exam.reset(q);
            scan();select(index);
            if(backup!=null)JOptionPane.showMessageDialog(this,"已恢复本题，原项目备份在\n"+backup);
        }catch(IOException ex){
            JOptionPane.showMessageDialog(this,"本题恢复未完成，请检查文件占用和写入权限。\n"+ex.getMessage());
        }
    }
    void submit(){
        if(grading||exam.finished())return;
        scan();
        StringBuilder pending=new StringBuilder();
        for(int i=0;i<numbers.length;i++){
            var q=exam.paper.get(i);
            if(q.program()?!states[i].equals("已运行"):exam.answer(q)<0)pending.append(i+1).append("  ");
        }
        String warning=pending.isEmpty()?"所有题目均已选择或运行。":"尚未作答或缺少有效结果的题号\n"+pending+"\n这些题按 0 分计。";
        if(JOptionPane.showConfirmDialog(this,warning+
            "\n请确认代码已保存且运行结束。交卷后成绩固定，不能继续作答。\n确定交卷吗？",
            "确认交卷",JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.OK_OPTION)return;
        long end=System.currentTimeMillis();
        grading=true;timer.stop();
        clock.setText(exam.elapsed(end));
        main.removeAll();main.add(Practice.info("正在检查 8 道编程题，请勿修改项目文件…"),BorderLayout.NORTH);
        main.revalidate();main.repaint();
        new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws Exception{exam.submit(end);return null;}
            protected void done(){
                grading=false;
                try{get();}
                catch(Exception ex){
                    JOptionPane.showMessageDialog(ExamPanel.this,"交卷未保存，请检查磁盘后重新交卷。\n"+ex.getMessage());
                    timer.start();render();return;
                }
                buildNav();scan();select(-1);
            }
        }.execute();
    }

    void render(){
        main.removeAll();
        if(index<0) overview();else item(exam.paper.get(index));
        revalidate();repaint();
    }
    void overview(){
        JPanel top=box(new BorderLayout(0,7),PALE);top.setBorder(pad(20,24,20,24));
        top.add(label("模拟考试成绩    "+exam.total()+" / 100",24,true,BLUE),BorderLayout.NORTH);
        top.add(label("单选题    "+exam.subtotal(false)+" / 20          编程题    "+exam.subtotal(true)+
                " / 80          用时    "+exam.elapsed(0),16,true,INK));
        main.add(top,BorderLayout.NORTH);
        JPanel grid=box(new GridLayout(0,1,0,2),WHITE);grid.setBorder(pad(10,18,10,18));
        for(int i=0;i<numbers.length;i++){
            int k=i;var q=exam.paper.get(i);
            String detail;
            if(!q.program()){
                int a=exam.answer(q);
                detail=(a<0?"未作答":"已选 "+ "ABCD".charAt(a))+"     正确 "+ "ABCD".charAt(q.correct());
            }else detail=exam.breakdown(q);
            var line=box(new BorderLayout(12,0),i%2==0?PALE:WHITE);
            var link=button((i+1)+".   "+language.view(q).name(),()->{select(k);tab=q.program()?2:1;render();},0);
            link.setHorizontalAlignment(SwingConstants.LEFT);link.setPreferredSize(new Dimension(235,32));
            link.setBorder(pad(4,8,4,8));line.add(link,BorderLayout.WEST);
            line.add(label(detail,13,false,GRAY));
            boolean full=Double.parseDouble(exam.score(q))==(q.program()?10:2);
            var mark=label(exam.score(q)+" / "+(q.program()?10:2),14,true,full?OK:BAD);
            mark.setPreferredSize(new Dimension(95,30));line.add(mark,BorderLayout.EAST);
            grid.add(line);
        }
        var page=box(new BorderLayout(),WHITE);page.add(grid,BorderLayout.NORTH);
        main.add(scroll(page));
        main.add(Practice.info("点击题名可查看本题作答与解析。"),BorderLayout.SOUTH);
    }

    void item(Engine.Task q){
        boolean done=exam.finished();
        boolean en=!q.program()&&language.english();
        var shown=language.view(q);
        var head=box(new BorderLayout(8,0),WHITE);head.setBorder(pad(12,18,12,10));
        var words=box(new GridLayout(2,1,0,3),WHITE);
        words.add(label((en?"Question "+(index+1)+"    ":"第 "+(index+1)+" 题    ")+shown.name(),18,true,INK));
        words.add(label(shown.category()+"    /    "+(q.program()?"编程题    10 分":en?"Single choice    2 points":"单项选择题    2 分")+
                (done?(en?"     Score    ":"     本题得分    ")+exam.score(q):""),13,false,GRAY));
        head.add(words);
        if(q.retired()){
            main.add(head,BorderLayout.NORTH);
            main.add(scroll(text("这道题已改版或移除。以下为交卷时保存的评分报告。\n\n"+exam.report(q),16,true,true)));
            main.add(Practice.info("历史分数保持不变。请通过左侧题号切换题目。"),BorderLayout.SOUTH);
            return;
        }
        if(!q.program()){
            var center=box(new GridBagLayout(),WHITE);
            center.add(language.toggle(this::render));head.add(center,BorderLayout.EAST);
        }
        if(q.program()&&!done){
            var actions=row(WHITE);
            actions.add(button("本题目录",()->{
                try{Desktop.getDesktop().open(exam.dir(q).toFile());}
                catch(Exception e){JOptionPane.showMessageDialog(this,exam.dir(q).toString());}
            },0));
            if(Practice.findEditor(System.getenv()).isPresent())
                actions.add(button("VS Code",()->Practice.openEditor(this,exam.dir(q)),0));
            actions.add(button("内置作答",()->{
                AnswerEditor.open(this,q,exam.dir(q),()->exam.elapsed(System.currentTimeMillis()),ran->scan());
            },1));
            var center=box(new GridBagLayout(),WHITE);center.add(actions);head.add(center,BorderLayout.EAST);
        }
        JPanel tabs=row(BAR);
        var pages=new ArrayList<String>();pages.add(en?"Question":"试题要求");
        if(q.program())pages.add("测试用例");
        if(done){
            if(q.program())pages.add("评分报告");
            pages.add(en?"Answer & explanation":"参考答案与解析");
        }
        for(int i=0;i<pages.size();i++){
            int k=i;
            tabs.add(button(pages.get(i),()->{tab=k;render();},tab==i?1:2));
        }
        var top=box(new BorderLayout(),WHITE);top.add(head);top.add(tabs,BorderLayout.SOUTH);main.add(top,BorderLayout.NORTH);
        if(q.program()){
            main.add(switch(tab){
                case 0 -> Practice.templateView(q);
                case 1 -> scroll(text(Practice.caseText(q,null),16,true,true));
                case 2 -> scroll(text(exam.report(q),16,true,true));
                default -> scroll(text(Practice.reference(q),16,true,true));
            });
        }else if(done){
            int a=exam.answer(q);
            StringBuilder s=new StringBuilder(ChoiceText.formatOptions(shown));
            s.append(en?"Your answer    ":"我的答案    ").append(a<0?(en?"Unanswered":"未作答"):"ABCD".charAt(a));
            if(tab==1)s.append(en?"        Correct answer    ":"        正确选项    ").append("ABCD".charAt(q.correct()))
                    .append(en?"\n\nExplanation\n\n":"\n\n【解析】\n\n").append(shown.explanation());
            var review=text(s.toString(),17,false,true);review.setWrapStyleWord(en);
            main.add(scroll(review));
        }else{
            main.add(Practice.question(shown,en,-1,exam.answer(q),k->{
                if(grading)return;
                try{exam.choose(q,k);scan();}
                catch(IOException e){JOptionPane.showMessageDialog(this,"选项未保存。\n"+e.getMessage());render();}
            }));
        }
        String hint=q.program()?"在内置作答中按 F5 运行，交卷后评分。":en?"Selections are saved automatically.":"选择后自动保存，交卷前可改选。";
        JPanel bottom=box(new BorderLayout(),PALE);bottom.setBorder(pad(8,16,8,7));
        if(!done)bottom.add(label(hint,13,false,GRAY));
        var turn=row(PALE);
        if(!done)turn.add(button("恢复本题",this::resetCurrent,0));
        var prev=button("上一题",()->select(index-1),0);prev.setEnabled(index>0);turn.add(prev);
        var next=button("下一题",()->select(index+1),0);next.setEnabled(index+1<numbers.length);turn.add(next);
        bottom.add(turn,BorderLayout.EAST);main.add(bottom,BorderLayout.SOUTH);
    }
}
