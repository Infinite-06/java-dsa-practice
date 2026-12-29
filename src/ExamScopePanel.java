import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.MatteBorder;
import javax.swing.event.*;

final class ExamScopePanel extends Ui {
    record Section(String title,List<Engine.Task> tasks,boolean all,int total){}
    final ExamScope scope;
    final JList<Section> sections=new JList<>();
    final JTextField search=new JTextField();
    final JPanel rows=box(new GridLayout(0,1),WHITE);
    final JScrollPane viewport;
    final JLabel summary=label("",14,true,INK),hint=label("",13,false,GRAY);
    final JButton save,selectAll,clear,reset;
    final List<Engine.Task> listed=new ArrayList<>();
    final Map<String,JCheckBox> checks=new LinkedHashMap<>();
    final Map<JCheckBox,List<Engine.Task>> parents=new LinkedHashMap<>();

    static void open(Practice owner,ExamScope scope){
        var dialog=new JDialog(SwingUtilities.getWindowAncestor(owner),"ALG    |    模拟考试    |    抽题范围",
                Dialog.ModalityType.DOCUMENT_MODAL);
        var panel=new ExamScopePanel(scope,owner.language,()->{
            try{scope.save(owner.home);dialog.dispose();}
            catch(IOException e){JOptionPane.showMessageDialog(dialog,"无法保存范围。\n"+e.getMessage());}
        },dialog::dispose);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.getRootPane().registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setMinimumSize(new Dimension(750,460));
        dialog.setSize(Math.min(960,Math.max(750,owner.getWidth()-50)),
                Math.min(700,Math.max(460,owner.getHeight()-48)));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private final class SectionRenderer extends JPanel implements ListCellRenderer<Section>{
        private final JLabel name=label("",14,false,INK), count=label("",12,false,GRAY);
        SectionRenderer(){
            super(new BorderLayout());
            add(name);add(count,BorderLayout.EAST);
        }
        @Override public Component getListCellRendererComponent(JList<? extends Section> list,Section item,
                                                                 int index,boolean selected,boolean focus){
            setBackground(selected?BLUE:item.all()?c(0xE2EDF9):PALE);
            setBorder(pad(0,item.all()?14:27,0,13));
            name.setText(item.title());name.setFont(font(14,item.all()));
            name.setForeground(selected?WHITE:item.all()?BLUE:INK);
            count.setText(scope.count(item.tasks())+"/"+item.total());
            count.setForeground(selected?WHITE:GRAY);
            return this;
        }
        @Override public void validate(){doLayout();}
    }

    final ChoiceText language;
    ExamScopePanel(ExamScope scope,ChoiceText language,Runnable commit,Runnable cancel){
        super(new BorderLayout());
        this.scope=scope;this.language=language;
        var head=box(new BorderLayout(0,5),WHITE);
        head.setBorder(pad(16,20,14,20));
        head.add(label("抽题范围",19,true,INK),BorderLayout.WEST);
        head.add(summary,BorderLayout.EAST);
        head.add(label("仅影响新试卷。每场抽取 10 道单选题和 8 道编程题，同一题号最多抽一种解法。",13,false,GRAY),BorderLayout.SOUTH);
        add(head,BorderLayout.NORTH);

        var model=new DefaultListModel<Section>();
        for(var bank:List.of(scope.choices,scope.programs)){
            model.addElement(new Section(bank==scope.choices?"全部单选题":"全部编程题",bank,true,ExamScope.countAll(bank)));
            var groups=new LinkedHashMap<String,List<Engine.Task>>();
            for(var q:bank)groups.computeIfAbsent(q.category(),k->new ArrayList<>()).add(q);
            groups.forEach((k,v)->model.addElement(new Section(k,v,false,ExamScope.countAll(v))));
        }
        sections.setModel(model);sections.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sections.setBackground(PALE);sections.setFixedCellHeight(32);
        sections.setCellRenderer(new SectionRenderer());
        var nav=scroll(sections);nav.setPreferredSize(new Dimension(219,1));
        nav.setBorder(new MatteBorder(1,0,0,1,LINE));nav.getViewport().setBackground(PALE);
        add(nav,BorderLayout.WEST);

        var body=box(new BorderLayout(),WHITE);
        var bar=box(new BorderLayout(10,0),PALE);
        bar.setBorder(pad(10,14,10,14));
        search.setFont(font(14,false));search.setToolTipText("在当前板块搜索题号、题名或题干");
        search.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1,1,1,1,LINE),pad(3,7,3,7)));
        bar.add(label("搜索",14,false,GRAY),BorderLayout.WEST);bar.add(search);
        var actions=row(PALE);
        selectAll=button("全选所列",()->bulk(true),0);
        clear=button("取消所列",()->bulk(false),0);
        actions.add(selectAll);actions.add(clear);bar.add(actions,BorderLayout.EAST);
        body.add(bar,BorderLayout.NORTH);
        var wrap=new JPanel(new BorderLayout()){
            @Override public Dimension getPreferredSize(){
                var size=super.getPreferredSize();
                if(getParent()!=null)size.width=getParent().getWidth();
                return size;
            }
        };
        wrap.setBackground(WHITE);
        wrap.add(rows,BorderLayout.NORTH);
        viewport=scroll(wrap);
        viewport.getVerticalScrollBar().setUnitIncrement(36);
        body.add(viewport);add(body);
        var bottom=box(new BorderLayout(12,0),PALE);bottom.setBorder(pad(11,14,11,10));
        reset=button("恢复全选",()->{scope.reset();update();},0);
        bottom.add(reset,BorderLayout.WEST);bottom.add(hint);
        var buttons=row(PALE);
        save=button("保存范围",commit,1);
        buttons.add(button("取消",cancel,0));buttons.add(save);
        bottom.add(buttons,BorderLayout.EAST);add(bottom,BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){rebuild();}
            public void removeUpdate(DocumentEvent e){rebuild();}
            public void changedUpdate(DocumentEvent e){}
        });
        sections.addListSelectionListener(e->{
            if(!e.getValueIsAdjusting()&&sections.getSelectedValue()!=null){
                if(search.getText().isEmpty())rebuild();else search.setText("");
            }
        });
        sections.setSelectedIndex(0);
    }

    private boolean matches(Engine.Task q,String term){
        if(term.isEmpty())return true;
        String text=q+" "+q.topic();
        if(!q.program()){
            var en=ChoiceText.translated(q);
            text+=" "+q.data()[3]+" "+en.name()+" "+en.data()[3];
        }
        return text.toLowerCase(Locale.ROOT).contains(term);
    }
    private void rebuild(){
        String term=search.getText().strip().toLowerCase(Locale.ROOT);
        rows.removeAll();checks.clear();parents.clear();listed.clear();
        for(var group:Engine.groups(sections.getSelectedValue().tasks()).values()){
            var visible=group.stream().filter(q->matches(q,term)).toList();
            if(visible.isEmpty())continue;
            listed.addAll(visible);
            boolean family=group.size()>1;
            if(family&&visible.size()==group.size()){
                var parent=check("",true,false);
                parents.put(parent,group);
                parent.addActionListener(e->{scope.select(group,parent.isSelected());update();});
            }
            for(var q:visible){
                var view=language.view(q);
                String title=family&&visible.size()==group.size()?q.variant():view.name();
                var b=check(q.code()+"     "+title,false,family&&visible.size()==group.size());
                b.setToolTipText(q.program()?q.name():view.data()[3]);
                b.addActionListener(e->{scope.select(List.of(q),b.isSelected());update();});
                checks.put(q.code(),b);
            }
        }
        if(listed.isEmpty()){
            var empty=label("没有匹配的题目，请更换关键词。",14,false,GRAY);
            empty.setBorder(pad(22,18,22,12));rows.add(empty);
        }
        viewport.getVerticalScrollBar().setValue(0);
        rows.revalidate();rows.repaint();update();
    }
    static final Icon PARTIAL=new Icon(){
        public int getIconWidth(){return 13;}
        public int getIconHeight(){return 13;}
        public void paintIcon(Component c,Graphics g,int x,int y){
            g.setColor(BLUE);g.fillRect(x,y,13,13);
            g.setColor(WHITE);g.fillRect(x+3,y+5,7,3);
        }
    };
    private JCheckBox check(String title,boolean parent,boolean child){
        var b=new JCheckBox(title);
        b.setFont(font(14,parent));b.setForeground(parent?BLUE:INK);
        b.setBackground(parent?PALE:WHITE);b.setOpaque(true);
        b.setIconTextGap(10);b.setBorderPainted(true);
        b.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,0,1,0,PALE),pad(7,child?44:16,7,12)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addFocusListener(new FocusAdapter(){
            public void focusGained(FocusEvent e){b.scrollRectToVisible(new Rectangle(b.getSize()));}
        });
        rows.add(b);
        return b;
    }
    private void bulk(boolean selected){scope.select(listed,selected);update();}
    private void update(){
        for(var q:listed)checks.get(q.code()).setSelected(scope.selected(q));
        parents.forEach((button,group)->{
            long n=group.stream().filter(scope::selected).count();
            button.setSelected(n==group.size());
            button.setIcon(n>0&&n<group.size()?PARTIAL:null);
            var q=group.get(0);
            button.setText(q.number()+"     "+q.title()+"     ("+n+"/"+group.size()+" 种解法)");
        });
        selectAll.setEnabled(listed.stream().anyMatch(q->!scope.selected(q)));
        clear.setEnabled(listed.stream().anyMatch(scope::selected));
        sections.repaint();summary.setText(scope.summary());
        String problem=scope.problem();
        save.setEnabled(problem.isEmpty());
        hint.setForeground(problem.isEmpty()?GRAY:BAD);
        hint.setText(!problem.isEmpty()?problem:scope.sortingCount()<ExamSession.MIN_SORTING
                ?"排序性质题不足 5 道，其余从已选单选题中补齐。":"优先抽 5 道排序性质题，编程题按板块均衡抽取。");
    }
}
