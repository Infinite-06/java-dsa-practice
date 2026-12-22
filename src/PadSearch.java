import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.event.*;

final class PadSearch extends JPanel {
    private final JavaPad pad;
    private final JTextField query=new JTextField(15),replacement=new JTextField(15);
    private final JLabel count=Ui.label("",12,false,Ui.GRAY);
    private final JPanel change=new JPanel(new BorderLayout(6,0));
    PadSearch(JavaPad pad){
        super(new GridLayout(0,1,0,4));
        this.pad=pad;
        var search=new JPanel(new BorderLayout(6,0));
        search.setBackground(Ui.PALE);change.setBackground(Ui.PALE);
        setBackground(Ui.PALE);setBorder(Ui.pad(5,8,5,8));
        add(search);add(change);setVisible(false);
        search.add(query);change.add(replacement);
        var buttons=Ui.row(Ui.PALE);
        buttons.add(count);buttons.add(action("上一个",()->find(false)));
        buttons.add(action("下一个",()->find(true)));buttons.add(action("关闭",this::hideBar));
        search.add(buttons,BorderLayout.EAST);
        var replace=Ui.row(Ui.PALE);
        replace.add(action("替换",this::single));replace.add(action("全部替换",this::all));
        change.add(replace,BorderLayout.EAST);
        query.addActionListener(e->find(true));replacement.addActionListener(e->single());
        query.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){find(true);}
            public void removeUpdate(DocumentEvent e){find(true);}
            public void changedUpdate(DocumentEvent e){}
        });
        for(var field:new JTextField[]{query,replacement}){
            field.setFont(new Font(Font.MONOSPACED,Font.PLAIN,14));
            field.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"),"hide");
            field.getInputMap().put(KeyStroke.getKeyStroke("F3"),"nextMatch");
            field.getActionMap().put("nextMatch",new AbstractAction(){public void actionPerformed(ActionEvent e){find(true);}});
            field.getInputMap().put(KeyStroke.getKeyStroke("shift F3"),"previous");
            field.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"),"previous");
            field.getActionMap().put("hide",new AbstractAction(){public void actionPerformed(ActionEvent e){hideBar();}});
            field.getActionMap().put("previous",new AbstractAction(){public void actionPerformed(ActionEvent e){find(false);}});
        }
    }
    private JButton action(String title,Runnable fn){
        JButton b=Ui.button(title,fn,0);b.setBorder(Ui.pad(4,7,4,7));return b;
    }
    void showBar(boolean replacing){
        pad.hideHints();
        String text=pad.getSelectedText();
        if(text!=null&&!text.contains("\n"))query.setText(text);
        change.setVisible(replacing);setVisible(true);revalidate();
        query.selectAll();query.requestFocusInWindow();
    }
    void hideBar(){setVisible(false);pad.requestFocusInWindow();}
    void find(boolean forward){
        String q=query.getText(),s=pad.getText();
        if(q.isEmpty()){count.setText("");return;}
        int i=forward?s.indexOf(q,pad.getSelectionEnd()):s.lastIndexOf(q,pad.getSelectionStart()-1);
        if(i<0)i=forward?s.indexOf(q):s.lastIndexOf(q);
        if(i<0){count.setText("无匹配");return;}
        int index=0,total=0;
        for(int j=s.indexOf(q);j>=0;j=s.indexOf(q,j+q.length())){total++;if(j<=i)index++;}
        count.setText(index+" / "+total);
        pad.select(i,i+q.length());pad.getCaret().setSelectionVisible(true);
        try{pad.scrollRectToVisible(pad.modelToView2D(i).getBounds());}catch(Exception ignored){}
    }
    private void single(){
        if(!query.getText().isEmpty()&&query.getText().equals(pad.getSelectedText()))
            pad.change(pad.getSelectionStart(),pad.getSelectionEnd(),replacement.getText());
        find(true);
    }
    private void all(){
        String s=pad.getText(),word=query.getText();
        if(word.isEmpty()||!s.contains(word))return;
        pad.change(0,s.length(),s.replace(word,replacement.getText()));count.setText("已替换");
    }
}
