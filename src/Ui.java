import java.awt.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.*;

class Ui extends JPanel {
    Ui(LayoutManager layout){super(layout);}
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
}
