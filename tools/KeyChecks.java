import java.awt.datatransfer.Clipboard;
import java.awt.event.*;
import javax.swing.*;

/** Send keystrokes to the editor, with a private clipboard and no desktop input. */
final class KeyChecks {
    static void press(JavaPad p,String name){
        KeyStroke key=KeyStroke.getKeyStroke(name);
        for(int id:new int[]{KeyEvent.KEY_PRESSED,KeyEvent.KEY_RELEASED})
            p.processKeyEvent(new KeyEvent(p,id,System.currentTimeMillis(),key.getModifiers(),key.getKeyCode(),KeyEvent.CHAR_UNDEFINED));
    }
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError("key: "+reason);}
    static void value(JavaPad p,String expected){check(p.getText().equals(expected),"expected "+expected+" but got "+p.getText());}
    static void verify(){
        Clipboard clipboard=new Clipboard("private");
        var p=new JavaPad(Engine.tasks(true).get(0),"abc\ndef",20,()->clipboard);
        try{
            press(p,"control A");check("abc\ndef".equals(p.getSelectedText()),"select all");
            p.select(0,3);press(p,"control C");p.setCaretPosition(7);press(p,"control V");value(p,"abc\ndefabc");
            p.select(7,10);press(p,"control X");value(p,"abc\ndef");
            press(p,"control V");value(p,"abc\ndefabc");
            press(p,"control Z");value(p,"abc\ndef");press(p,"control Y");value(p,"abc\ndefabc");
            press(p,"control Z");press(p,"control shift Z");value(p,"abc\ndefabc");
            p.setCaretPosition(0);press(p,"control C");p.setCaretPosition(5);press(p,"control V");value(p,"abc\nabc\ndefabc");
            p.setCaretPosition(0);press(p,"control X");value(p,"abc\ndefabc");
            p.setText("a\nb");p.setCaretPosition(0);press(p,"TAB");value(p,"    a\nb");
            press(p,"shift TAB");value(p,"a\nb");
            press(p,"control SLASH");value(p,"// a\nb");press(p,"control SLASH");value(p,"a\nb");
            press(p,"alt DOWN");value(p,"b\na");press(p,"alt UP");value(p,"a\nb");
            press(p,"alt shift DOWN");value(p,"a\na\nb");press(p,"control shift K");value(p,"a\nb");
            p.setCaretPosition(0);press(p,"alt shift UP");value(p,"a\na\nb");
            p.setCaretPosition(0);press(p,"control ENTER");value(p,"a\n\na\nb");
            p.setText("void f(){int x=1;}");press(p,"alt shift F");value(p,"void f() {\n    int x = 1;\n}");
            p.setText("abc def abc");p.setCaretPosition(1);press(p,"control D");check("abc".equals(p.getSelectedText()),"word");
            press(p,"control D");check(p.getSelectionStart()==8,"next word");
            press(p,"control F");check(p.search.isVisible(),"find");
            press(p,"F3");int first=p.getSelectionStart();press(p,"shift F3");check(first!=p.getSelectionStart(),"find previous");
            press(p,"control H");check(p.search.getComponent(1).isVisible(),"replace");
            p.search.hideBar();
            int size=p.getFont().getSize();
            p.dispatchEvent(new MouseWheelEvent(p,MouseEvent.MOUSE_WHEEL,System.currentTimeMillis(),InputEvent.CTRL_DOWN_MASK,
                0,0,0,false,MouseWheelEvent.WHEEL_UNIT_SCROLL,1,-1));
            check(p.getFont().getSize()==size+1,"wheel");
            press(p,"control 0");check(p.getFont().getSize()==size,"reset zoom");
            System.out.println("OK: key events, selection, clipboard, undo, lines, search, format and zoom");
        }finally{p.dispose();}
    }
    public static void main(String[] args)throws Exception{SwingUtilities.invokeAndWait(KeyChecks::verify);}
}
