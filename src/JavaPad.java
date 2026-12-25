import java.awt.*;
import java.awt.event.*;
import java.awt.datatransfer.*;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.*;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.event.*;
import javax.swing.text.*;
import javax.swing.undo.*;

/** Editing surface shared by practice and timed papers. All Swing updates run on the EDT. */
final class JavaPad extends JTextPane {
    private static final int BASE_SIZE=17;
    static final String STEP=JavaAssist.INDENT;
    private static final String OPEN="({[\"'", CLOSE=")}]\"'";
    private final JavaAssist assist;
    private final UndoManager history=new UndoManager();
    private boolean replaying;
    private final int firstLine;
    private final Timer colorTimer,completionTimer,problemTimer;
    private final ExecutorService compiler=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"ALG-java-assist");t.setDaemon(true);return t;
    });
    private final JPopupMenu popup=new JPopupMenu();
    private final JList<JavaAssist.Item> choices=new JList<>();
    private final JLabel help=Ui.label("",12,false,Ui.GRAY);
    final PadSearch search=new PadSearch(this);
    final JLabel position=Ui.label("",13,false,Ui.GRAY);
    final JLabel feedback=Ui.label("",13,false,Ui.GRAY);
    private List<JavaAssist.Problem> problems=List.of();
    private final List<Object> marks=new ArrayList<>();
    private Object row,match1,match2;
    private JavaAssist.Call activeCall;
    private String signature="";
    private Position snippetStop;
    private boolean disposed,typing,manual,acceptWhenReady;
    private volatile int revision;
    private volatile String requested;
    private String cached;
    private List<JavaAssist.Item> members=List.of();
    private static final Pattern TOKEN=Pattern.compile(
        "//[^\\n]*|/\\*(?s:.*?)(?:\\*/|\\z)|\"(?:\\\\.|[^\"\\\\\\n])*+(?:\"|(?=\\n|\\z))|'(?:\\\\.|[^'\\\\\\n])*+(?:'|(?=\\n|\\z))|"+
        "\\b(?:0[xX][\\da-fA-F_]+|\\d[\\d_]*(?:\\.\\d+)?)[fFdDlL]?|\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*");
    private static final Color ACTIVE=Ui.c(0xEDF5FF);
    private static final Map<Integer,AttributeSet> STYLES=new HashMap<>();

    JavaPad(Engine.Task task,String body,int firstLine) {
        this(task,body,firstLine,()->Toolkit.getDefaultToolkit().getSystemClipboard());
    }
    JavaPad(Engine.Task task,String body,int firstLine,java.util.function.Supplier<Clipboard> clipboard) {
        this.firstLine=firstLine;assist=new JavaAssist(task);
        setEditorKit(new CodeEditorKit());
        setFont(new Font("Consolas",Font.PLAIN,BASE_SIZE));setForeground(Ui.INK);
        setBackground(Color.WHITE);setCaretColor(Ui.BLUE);setSelectionColor(Ui.c(0xBADBFA));
        setBorder(Ui.pad(12,10,22,20));setFocusTraversalKeysEnabled(false);
        setText(body.replace("\t",STEP));setCaretPosition(0);
        colorTimer=once(55,this::colorize);
        completionTimer=once(105,()->suggest(false));
        problemTimer=once(750,this::diagnose);
        configurePopup();
        // Swing's styled edits keep references to leaf elements. Recoloring splits these
        // elements, so replaying an old element edit can corrupt the paragraph layout.
        // Keep only the text delta, and always let the live document rebuild its views.
        ((AbstractDocument)getDocument()).setDocumentFilter(new TextChanges());
        getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){changed();}
            public void removeUpdate(DocumentEvent e){changed();}
            public void changedUpdate(DocumentEvent e){}
            void changed(){
                revision++;acceptWhenReady=false;hideHints();clearProblems();
                colorTimer.restart();problemTimer.restart();
                if(typing)completionTimer.restart();
                gutter.revalidate();gutter.repaint();
            }
        });
        addCaretListener(e->{
            refreshPosition();
            if(!typing){hideHints();acceptWhenReady=false;}
            else if(completionTimer.isRunning())completionTimer.restart();
        });
        addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){hideHints();}});
        bind("control C",()->copyTo(clipboard.get(),false));
        bind("control X",()->copyTo(clipboard.get(),true));
        bind("control V",()->pasteFrom(clipboard.get()));
        bind("control A",this::selectAll);
        bind("control Z",()->undo(false));bind("control Y",()->undo(true));
        bind("control shift Z",()->undo(true));
        bind("control SPACE",()->suggest(true));bind("alt SLASH",()->suggest(true));
        bind("control SLASH",()->block(0));
        bind("TAB",()->tab(false));bind("shift TAB",()->tab(true));
        bind("ENTER",()->{if(popup.isVisible())accept();else newline();});
        bind("BACK_SPACE",this::erase);
        bind("control shift K",()->moveLine(0,false));
        bind("alt UP",()->moveLine(-1,false));bind("alt DOWN",()->moveLine(1,false));
        bind("alt shift DOWN",()->moveLine(1,true));bind("alt shift UP",()->moveLine(-1,true));
        bind("control D",this::nextOccurrence);
        bind("F8",this::nextProblem);
        bind("control shift SPACE",()->signatureHelp(true));
        bind("alt shift F",this::reindent);
        bind("control G",this::goTo);
        bind("control F",()->search.showBar(false));
        bind("control H",()->search.showBar(true));
        bind("F3",()->search.find(true));
        bind("shift F3",()->search.find(false));
        bind("control ENTER",()->{setCaretPosition(Math.min(getDocument().getLength(),
            root().getElement(lineAt(getCaretPosition())).getEndOffset()-1));newline();});
        bind("control EQUALS",()->zoom(1));bind("control MINUS",()->zoom(-1));
        bind("control 0",()->zoom(BASE_SIZE-getFont().getSize()));
        addMouseWheelListener(e->{
            if(e.isControlDown()){zoom(-e.getWheelRotation());e.consume();}
            else getParent().dispatchEvent(SwingUtilities.convertMouseEvent(this,e,getParent()));
        });
        feedback.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        feedback.addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){nextProblem();}});
        ToolTipManager.sharedInstance().registerComponent(this);
        colorize();refreshPosition();problemTimer.restart();
    }
    private Timer once(int delay,Runnable fn){
        Timer t=new Timer(delay,e->{if(!disposed)fn.run();});t.setRepeats(false);return t;
    }
    void dispose(){
        disposed=true;revision++;hideHints();problemTimer.stop();colorTimer.stop();compiler.shutdownNow();
        ToolTipManager.sharedInstance().unregisterComponent(this);
    }
    @Override public boolean getScrollableTracksViewportWidth(){
        return getParent()==null || getUI().getPreferredSize(this).width<=getParent().getWidth();
    }
    @Override public String getText(){
        try{return getDocument().getText(0,getDocument().getLength());}
        catch(BadLocationException ex){throw new IllegalStateException(ex);}
    }
    private Element root(){return getDocument().getDefaultRootElement();}
    private int lineAt(int p){return root().getElementIndex(p);}
    private int offset(int line){return root().getElement(line).getStartOffset();}
    private void zoom(int by){
        setFont(getFont().deriveFont((float)Math.max(11,Math.min(28,getFont().getSize()+by))));
        gutter.revalidate();gutter.repaint();refreshPosition();
    }
    final JComponent gutter=new JComponent(){
        public Dimension getPreferredSize(){
            int digits=Math.max(3,String.valueOf(firstLine+root().getElementCount()).length());
            return new Dimension(getFontMetrics(JavaPad.this.getFont()).charWidth('0')*digits+24,JavaPad.this.getPreferredSize().height);
        }
        protected void paintComponent(Graphics g){
            g.setColor(Ui.c(0xF7F9FC));g.fillRect(0,0,getWidth(),getHeight());
            g.setFont(JavaPad.this.getFont());var fm=g.getFontMetrics();
            var clip=g.getClipBounds();
            int begin=lineAt(viewToModel2D(new Point(2,clip.y)));
            int current=lineAt(getCaretPosition());
            for(int i=begin;i<root().getElementCount();i++)try{
                Rectangle2D r=modelToView2D(offset(i));if(r==null||r.getY()>clip.getMaxY())break;
                String n=Integer.toString(firstLine+i);
                int y=(int)r.getY();
                if(i==current){g.setColor(ACTIVE);g.fillRect(0,y,getWidth(),(int)r.getHeight());}
                g.setColor(i==current?Ui.BLUE:Ui.c(0x76879D));g.drawString(n,getWidth()-9-fm.stringWidth(n),y+fm.getAscent());
                for(var p:problems)if(lineAt(p.start())==i){g.setColor(Ui.BAD);g.fillOval(4,y+6,6,6);break;}
            }catch(BadLocationException ignored){break;}
        }
    };
    private void bind(String key,Runnable action){
        getInputMap().put(KeyStroke.getKeyStroke(key),key);
        getActionMap().put(key,new AbstractAction(){public void actionPerformed(ActionEvent e){
            if(isEditable())action.run();
        }});
    }
    private static final DataFlavor WHOLE_LINE=new DataFlavor("application/x-alg-line;class=java.lang.String","ALG line");
    static final class Clip extends StringSelection {
        Clip(String text){super(text);}
        public DataFlavor[] getTransferDataFlavors(){return new DataFlavor[]{DataFlavor.stringFlavor,WHOLE_LINE};}
        public boolean isDataFlavorSupported(DataFlavor f){return WHOLE_LINE.equals(f)||super.isDataFlavorSupported(f);}
        public Object getTransferData(DataFlavor f)throws java.io.IOException,UnsupportedFlavorException {
            return super.getTransferData(WHOLE_LINE.equals(f)?DataFlavor.stringFlavor:f);
        }
    }
    void copyTo(Clipboard clipboard,boolean cut){
        hideHints();
        boolean whole=getSelectionStart()==getSelectionEnd();
        String s=getText();
        int line=lineAt(getCaretPosition()),a=whole?offset(line):getSelectionStart();
        int b=whole?Math.min(s.length(),root().getElement(line).getEndOffset()-1):getSelectionEnd();
        String copied=s.substring(a,b);
        try{clipboard.setContents(whole?new Clip(copied+"\n"):new StringSelection(copied),null);}
        catch(IllegalStateException ex){feedback.setText("剪贴板忙，请重试");return;}
        if(cut&&isEditable()){
            if(whole)moveLine(0,false);
            else replace(a,b,"",a);
        }
    }
    void pasteFrom(Clipboard clipboard){
        if(!isEditable())return;
        try{
            if(!clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor))return;
            String s=((String)clipboard.getData(DataFlavor.stringFlavor)).replace("\r\n","\n").replace('\r','\n').replace("\t",STEP);
            if(clipboard.isDataFlavorAvailable(WHOLE_LINE)&&getSelectionStart()==getSelectionEnd()&&s.endsWith("\n")){
                int pos=getCaretPosition(),a=offset(lineAt(pos));
                replace(a,a,s,pos+s.length());
            }else insert(s);
        }catch(Exception ex){feedback.setText("无法读取剪贴板，请重试");}
    }
    private void undo(boolean redo){
        hideHints();
        snippetStop=null;
        if(redo&&history.canRedo())history.redo();
        else if(!redo&&history.canUndo())history.undo();
    }
    private final class TextChanges extends DocumentFilter {
        @Override public void insertString(FilterBypass fb,int at,String value,AttributeSet attrs)throws BadLocationException{
            replace(fb,at,0,value,attrs);
        }
        @Override public void remove(FilterBypass fb,int at,int length)throws BadLocationException{
            replace(fb,at,length,"",null);
        }
        @Override public void replace(FilterBypass fb,int at,int length,String value,AttributeSet attrs)throws BadLocationException{
            String before=fb.getDocument().getText(at,length);
            String after=value==null?"":value;
            int anchor=getCaret().getMark(),dot=getCaret().getDot();
            fb.replace(at,length,after,attrs);
            if(replaying||before.equals(after))return;
            history.addEdit(new AbstractUndoableEdit(){
                @Override public void undo(){
                    super.undo();restore(at,after.length(),before,anchor,dot);
                }
                @Override public void redo(){
                    super.redo();restore(at,before.length(),after,at+after.length(),at+after.length());
                }
            });
        }
    }
    private void restore(int at,int length,String value,int anchor,int dot){
        replaying=true;
        try{edit(at,at+length,value,anchor,dot);}
        finally{replaying=false;}
    }
    private void edit(int a,int b,String value,int anchor,int dot){
        try{
            ((AbstractDocument)getDocument()).replace(a,b-a,value,null);
            setCaretPosition(anchor);moveCaretPosition(dot);
        }catch(BadLocationException ex){throw new IllegalArgumentException(ex);}
    }
    private void replace(int a,int b,String text,int caret){edit(a,b,text,caret,caret);}
    private void insert(String s){
        replace(getSelectionStart(),getSelectionEnd(),s,getSelectionStart()+s.length());
    }
    @Override protected void processKeyEvent(KeyEvent e){
        if(isEditable()&&e.getID()==KeyEvent.KEY_PRESSED&&popup.isVisible()){
            int k=e.getKeyCode();
            if(k==KeyEvent.VK_ESCAPE){hideHints();e.consume();return;}
            if(k==KeyEvent.VK_UP||k==KeyEvent.VK_DOWN||k==KeyEvent.VK_PAGE_DOWN||k==KeyEvent.VK_PAGE_UP){
                int step=k==KeyEvent.VK_UP?-1:k==KeyEvent.VK_DOWN?1:k==KeyEvent.VK_PAGE_UP?-7:7;
                int index=Math.max(0,Math.min(choices.getModel().getSize()-1,choices.getSelectedIndex()+step));
                choices.setSelectedIndex(index);choices.ensureIndexIsVisible(index);e.consume();return;
            }
        }
        if(e.getID()==KeyEvent.KEY_PRESSED&&e.getKeyCode()==KeyEvent.VK_ESCAPE){
            hideHints();snippetStop=null;activeCall=null;signature="";feedback.setText("");refreshPosition();return;
        }
        if(isEditable()&&e.getID()==KeyEvent.KEY_TYPED&&!e.isControlDown()&&!e.isAltDown()
            &&e.getKeyChar()>=32&&e.getKeyChar()!=127&&e.getKeyChar()!=KeyEvent.CHAR_UNDEFINED){
            type(e.getKeyChar());e.consume();return;
        }
        super.processKeyEvent(e);
    }
    void type(char c){
        String s=getText();int a=getSelectionStart(),b=getSelectionEnd();
        int left=OPEN.indexOf(c);
        boolean hint=Character.isJavaIdentifierPart(c)||c=='.';
        typing=hint;
        try{
            if(left>=0&&b>a){
                edit(a,b,c+s.substring(a,b)+CLOSE.charAt(left),a+1,b+1);return;
            }
            if(CLOSE.indexOf(c)>=0&&a==b&&b<s.length()&&s.charAt(b)==c&&!(a>0&&s.charAt(a-1)=='\\')){
                setCaretPosition(a+1);return;
            }
            if(left>=0&&!insideLiteral(s,a)&&(b==s.length()||!Character.isJavaIdentifierPart(s.charAt(b)))){
                replace(a,b,""+c+CLOSE.charAt(left),a+1);return;
            }
            if(c=='}'&&a==b&&!insideLiteral(s,a)){
                int begin=offset(lineAt(a));String prefix=s.substring(begin,a);
                if(prefix.isBlank()&&prefix.length()>=4){
                    replace(a-4,a,"}",a-3);return;
                }
            }
            insert(""+c);
        }finally{
            typing=false;
            if(c=='(')signatureHelp(false);
        }
    }
    private static String indent(String line){return line.substring(0,line.length()-line.stripLeading().length());}
    void newline(){
        String s=getText();int a=getSelectionStart(),b=getSelectionEnd();
        String raw=s.substring(offset(lineAt(a)),a),base=indent(raw);
        String line=masked(raw).stripTrailing();
        boolean extra=line.endsWith("{")||line.endsWith("(")||line.endsWith("[")||
            line.matches("\\s*(?:(?:if|for|while|else if)\\s*\\(.*\\)|else|do)");
        String next="\n"+base+(extra?STEP:"");
        if(raw.stripLeading().startsWith("/**")||raw.stripLeading().startsWith("* "))next="\n"+base+" * ";
        String tail="";
        if(extra&&b<s.length()&&!line.isEmpty()){
            int i=OPEN.indexOf(line.charAt(line.length()-1));
            if(i>=0&&s.charAt(b)==CLOSE.charAt(i))tail="\n"+base;
        }
        replace(a,b,next+tail,a+next.length());
    }
    void erase(){
        String s=getText();int a=getSelectionStart(),b=getSelectionEnd();
        if(a!=b){insert("");return;}
        if(a==0)return;
        int left=OPEN.indexOf(s.charAt(a-1));
        if(left>=0&&b<s.length()&&CLOSE.charAt(left)==s.charAt(b)){replace(a-1,b+1,"",a-1);return;}
        String prefix=s.substring(offset(lineAt(a)),a);
        int n=!prefix.isEmpty()&&prefix.isBlank()?1+(prefix.length()-1)%4:Character.charCount(s.codePointBefore(a));
        replace(a-n,b,"",a-n);
    }
    void tab(boolean reverse){
        if(!reverse&&popup.isVisible()){accept();return;}
        if(reverse||getSelectionStart()!=getSelectionEnd()){block(reverse?-1:1);return;}
        int p=getCaretPosition();var prefix=JavaAssist.prefix(getText(),p);
        if(snippetStop!=null){
            int stop=snippetStop.getOffset();snippetStop=null;
            if(stop>p&&lineAt(p)+1==lineAt(stop)){setCaretPosition(stop);return;}
        }
        if((prefix.member()||!prefix.text().isEmpty())&&!insideLiteral(getText(),p)){
            if(prefix.member()||completionTimer.isRunning()){
                suggest(false);
                if(popup.isVisible()){accept();return;}
                if(prefix.member()&&requested!=null){acceptWhenReady=true;return;}
            }
        }
        insert(" ".repeat(4-(p-offset(lineAt(p)))%4));
    }
    private int lastLine(){return lineAt(Math.max(getSelectionStart(),getSelectionEnd()-1));}
    void block(int action){
        int x=getSelectionStart(),y=getSelectionEnd(),a=offset(lineAt(x));
        String s=getText();int b=Math.min(s.length(),root().getElement(lastLine()).getEndOffset()-1);
        String[] rows=s.substring(a,b).split("\n",-1);
        boolean remove=Arrays.stream(rows).filter(t->!t.isBlank()).allMatch(t->t.stripLeading().startsWith("//"));
        for(int i=0;i<rows.length;i++){
            String t=rows[i],pad=indent(t),content=t.substring(pad.length());
            if(action>0)rows[i]=STEP+t;
            else if(action<0)rows[i]=t.substring(Math.min(4,pad.length()));
            else if(!content.isEmpty()||rows.length==1)
                rows[i]=pad+(remove&&content.startsWith("//")?content.replaceFirst("^// ?",""):"// "+content);
        }
        String result=String.join("\n",rows);
        if(x==y)replace(a,b,result,Math.max(a,x+result.length()-(b-a)));
        else edit(a,b,result,a,a+result.length());
    }
    void change(int start,int end,String replacement){
        if(isEditable())replace(start,end,replacement,start+replacement.length());
    }
    void jump(int line){
        int i=Math.min(root().getElementCount()-1,Math.max(0,line-firstLine));
        setCaretPosition(offset(i));requestFocusInWindow();
    }
    private void goTo(){
        String value=JOptionPane.showInputDialog(this,"转到 Test.java 行号（"+firstLine+"–"+
                (firstLine+root().getElementCount()-1)+"）");
        if(value!=null)try{jump(Integer.parseInt(value.strip()));}catch(NumberFormatException ignored){}
    }
    void reindent(){
        hideHints();
        String s=getText(),next=JavaFormat.format(s);
        if(!s.equals(next)){
            snippetStop=null;
            int mark=JavaFormat.map(s,next,getCaret().getMark());
            int dot=JavaFormat.map(s,next,getCaretPosition());
            edit(0,s.length(),next,mark,dot);
        }
    }
    private void moveLine(int direction,boolean copy){
        int first=lineAt(getSelectionStart()),last=lastLine();
        int a=offset(first),x=getSelectionStart()-a,y=getSelectionEnd()-a;
        String s=getText();int b=Math.min(s.length(),root().getElement(last).getEndOffset()-1);
        String block=s.substring(a,b);
        int base=a;
        if(direction==0){
            int begin=b==s.length()?Math.max(0,a-1):a;
            replace(begin,Math.min(b+1,s.length()),"",begin);return;
        }
        String value;
        if(copy){
            value=block+"\n"+block;if(direction>0)base+=block.length()+1;
        }else if(direction<0){
            if(first==0)return;
            int prev=offset(first-1);value=block+"\n"+s.substring(prev,a-1);a=base=prev;
        }else{
            if(last+1>=root().getElementCount())return;
            int next=Math.min(s.length(),root().getElement(last+1).getEndOffset()-1);
            value=s.substring(b+1,next)+"\n"+block;base+=next-b;b=next;
        }
        edit(a,b,value,base+x,Math.min(a+value.length(),base+y));
    }
    private void nextOccurrence(){
        String s=getText();int a=getSelectionStart(),b=getSelectionEnd();
        if(a==b){
            while(a>0&&Character.isJavaIdentifierPart(s.charAt(a-1)))--a;
            while(b<s.length()&&Character.isJavaIdentifierPart(s.charAt(b)))++b;
            select(a,b);return;
        }
        String word=s.substring(a,b);int found=s.indexOf(word,b);
        if(found<0)found=s.indexOf(word);
        if(found>=0)select(found,found+word.length());
    }

    private void configurePopup(){
        popup.setFocusable(false);popup.setBorder(BorderFactory.createLineBorder(Ui.c(0xAEC4D8)));
        choices.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        choices.setFocusable(false);choices.setFixedCellHeight(26);
        choices.setCellRenderer((list,item,index,selected,focus)->{
            var bg=selected?Ui.c(0xDCEBFF):Color.WHITE;
            var cell=Ui.box(new BorderLayout(12,0),bg);cell.setBorder(Ui.pad(2,8,2,8));
            var name=Ui.label(item.name(),14,true,Ui.INK);
            name.setFont(getFont().deriveFont(Font.BOLD,14f));
            cell.add(name,BorderLayout.WEST);
            var type=Ui.label(item.detail(),13,false,Ui.GRAY);
            type.setHorizontalAlignment(SwingConstants.RIGHT);cell.add(type);
            return cell;
        });
        choices.addListSelectionListener(e->{
            var item=choices.getSelectedValue();
            if(item!=null)help.setText("  "+item.name()+"   "+item.detail());
        });
        choices.addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){
            int i=choices.locationToIndex(e.getPoint());
            if(i>=0){choices.setSelectedIndex(i);accept();requestFocusInWindow();}
        }});
        var scroll=Ui.scroll(choices);scroll.setFocusable(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        help.setBorder(Ui.pad(4,2,5,4));
        popup.setLayout(new BorderLayout());popup.add(scroll);popup.add(help,BorderLayout.SOUTH);
    }
    void hideHints(){
        requested=null;manual=false;acceptWhenReady=false;
        popup.setVisible(false);completionTimer.stop();
    }
    void suggest(boolean explicit){
        completionTimer.stop();
        if(!isEditable()||disposed||getSelectionStart()!=getSelectionEnd())return;
        String s=getText();int pos=getCaretPosition();var prefix=JavaAssist.prefix(s,pos);
        if(s.length()>60000||insideLiteral(s,pos))return;
        String query=prefix.text();
        if(!explicit&&!prefix.member()&&(query.isEmpty()||Character.isDigit(query.charAt(0))))return;
        if(!explicit&&JavaAssist.KEYWORDS.contains(query)&&!Set.of("if","while","for").contains(query))return;
        manual=explicit;
        String key=s.substring(0,prefix.start())+'\0'+s.substring(pos);
        if(key.equals(cached)){showItems(members);return;}
        requested=key;
        showItems(List.of());
        compiler.submit(()->{
            if(!key.equals(requested))return;
            var result=assist.analyze(s,pos,true);
            SwingUtilities.invokeLater(()->{
                if(disposed||!key.equals(requested)||!isEditable())return;
                requested=null;cached=key;members=result.items();
                showItems(members);
                if(acceptWhenReady){acceptWhenReady=false;if(popup.isVisible())accept();}
            });
        });
    }
    private void showItems(List<JavaAssist.Item> typed){
        if(!isShowing()||!isFocusOwner())return;
        int pos=getCaretPosition();String s=getText();var prefix=JavaAssist.prefix(s,pos);
        var list=assist.quick(s,pos);list.addAll(typed);
        var ranked=JavaAssist.rank(list,prefix.text());
        if(ranked.isEmpty()){
            popup.setVisible(false);
            if(manual&&requested==null)feedback.setText("没有可用的补全项");
            return;
        }
        var prior=choices.getSelectedValue();
        int priorIndex=choices.getSelectedIndex();
        choices.setListData(ranked.toArray(JavaAssist.Item[]::new));
        int index=priorIndex>0&&prior!=null?ranked.indexOf(prior):0;
        choices.setSelectedIndex(Math.max(0,index));choices.ensureIndexIsVisible(Math.max(0,index));
        try{
            Rectangle r=modelToView2D(prefix.start()).getBounds();
            Rectangle visible=getVisibleRect();
            int width=Math.min(480,Math.max(255,visible.width-12));
            int height=26*Math.min(ranked.size(),8)+29;
            popup.setPopupSize(width,height);
            int x=Math.max(visible.x,Math.min(r.x,visible.x+visible.width-width));
            int y=r.y+r.height+2;
            if(y+height>visible.y+visible.height&&r.y-visible.y>=height)y=r.y-height-2;
            popup.show(this,x,y);
        }catch(BadLocationException ignored){hideHints();}
    }
    private void accept(){
        var item=choices.getSelectedValue();hideHints();
        if(item!=null)apply(item);
    }
    void apply(JavaAssist.Item item){
        int pos=getCaretPosition();String s=getText();
        int start=JavaAssist.prefix(s,pos).start(),end=pos;
        if(!item.name().regionMatches(true,0,s.substring(start,pos),0,pos-start))return;
        while(end<s.length()&&Character.isJavaIdentifierPart(s.charAt(end)))end++;
        String base=indent(s.substring(offset(lineAt(start)),start));
        String value=item.insert().replace("\n","\n"+base);
        if(end<s.length()&&s.charAt(end)=='('&&value.contains("("))value=value.substring(0,value.indexOf('('));
        int marker=value.indexOf(JavaAssist.CURSOR);
        value=value.replace(JavaAssist.CURSOR,"");
        replace(start,end,value,start+(marker<0?value.length():marker));
        snippetStop=null;
        if(marker>=0&&value.contains("\n")){
            int next=value.indexOf("\n",marker);
            if(next>=0&&value.startsWith("\n"+base+STEP,next)){
                try{snippetStop=getDocument().createPosition(start+next+1+base.length()+STEP.length());}
                catch(BadLocationException ignored){}
            }
        }
        if(marker>=0&&item.detail().contains(" → ")){
            activeCall=JavaAssist.callAt(getText(),getCaretPosition());
            if(activeCall!=null){signature=item.name()+item.detail();showSignature();}
        }
    }

    private void signatureHelp(boolean explicit){
        String s=getText();int pos=getCaretPosition();
        var call=JavaAssist.callAt(s,pos);
        if(call==null||insideLiteral(s,pos))return;
        activeCall=call;
        compiler.submit(()->{
            var details=assist.signatures(s,call);
            SwingUtilities.invokeLater(()->{
                if(disposed||!call.equals(activeCall))return;
                if(!details.isEmpty()){
                    signature=String.join("    |    ",details);
                    showSignature();
                }else if(explicit)feedback.setText("无法确定此处的方法签名");
            });
        });
    }
    private void showSignature(){
        feedback.setForeground(Ui.BLUE);feedback.setText(signature);feedback.setToolTipText(signature);
    }
    private void diagnose(){
        if(!isEditable())return;
        String s=getText();int version=revision;
        if(s.isBlank()||s.length()>60000)return;
        compiler.submit(()->{
            if(version!=revision)return;
            var result=assist.analyze(s,0,false);
            SwingUtilities.invokeLater(()->{
                if(disposed||version!=revision)return;
                clearProblems();problems=result.problems();
                for(var p:problems)try{
                    marks.add(getHighlighter().addHighlight(p.start(),p.end(),new Squiggle()));
                }catch(BadLocationException ignored){}
                gutter.repaint();refreshPosition();
            });
        });
    }
    private void clearProblems(){
        for(var m:marks)getHighlighter().removeHighlight(m);
        marks.clear();problems=List.of();feedback.setText("");feedback.setToolTipText(null);
    }
    private void nextProblem(){
        if(problems.isEmpty())return;
        var p=problems.stream().filter(x->x.start()>getCaretPosition()).findFirst().orElse(problems.get(0));
        requestFocusInWindow();setCaretPosition(p.start());
    }
    @Override public String getToolTipText(MouseEvent event){
        int off=viewToModel2D(event.getPoint());
        for(var p:problems)if(p.start()<=off&&off<=p.end())return p.text().replace('\n',' ');
        return null;
    }
    static class Squiggle extends LayeredHighlighter.LayerPainter {
        public void paint(Graphics g,int a,int b,Shape area,JTextComponent c){}
        public Shape paintLayer(Graphics g,int a,int b,Shape area,JTextComponent c,View v){
            try{
                Rectangle r=v.modelToView(a,Position.Bias.Forward,b,Position.Bias.Backward,area).getBounds();
                g.setColor(Ui.BAD);int y=r.y+r.height-2;
                for(int x=r.x;x<r.x+Math.max(4,r.width);x+=4){
                    g.drawLine(x,y,x+2,y-2);g.drawLine(x+2,y-2,x+4,y);
                }
                return r;
            }catch(BadLocationException e){return null;}
        }
    }
    private static boolean literal(String token){return "/\"'".indexOf(token.charAt(0))>=0;}
    static String masked(String s){
        StringBuilder b=new StringBuilder(s);var m=TOKEN.matcher(s);
        while(m.find())if(literal(m.group()))for(int i=m.start();i<m.end();i++)if(s.charAt(i)!='\n')b.setCharAt(i,' ');
        return b.toString();
    }
    static boolean insideLiteral(String s,int pos){
        var m=TOKEN.matcher(s);
        while(m.find()&&m.start()<pos){
            if(!literal(m.group())||m.end()<pos)continue;
            String t=m.group();
            if(m.end()>pos||t.startsWith("//"))return true;
            if(t.startsWith("/*"))return !t.endsWith("*/");
            return t.length()==1||t.charAt(t.length()-1)!=t.charAt(0)||t.charAt(t.length()-2)=='\\';
        }
        return false;
    }
    private static AttributeSet style(int color){
        return STYLES.computeIfAbsent(color,k->{
            var a=new SimpleAttributeSet();StyleConstants.setForeground(a,Ui.c(k));return a;
        });
    }
    void colorize(){
        String s=getText();StyledDocument doc=getStyledDocument();
        doc.setCharacterAttributes(0,s.length(),style(0x1D3551),true);
        if(s.length()>60000)return;
        var m=TOKEN.matcher(s);
        while(m.find()){
            String t=m.group();char c=t.charAt(0);int rgb;
            int after=m.end();while(after<s.length()&&s.charAt(after)==' ')after++;
            if(c=='/')rgb=0x428242;
            else if(literal(t))rgb=0xA33216;
            else if(Character.isDigit(c))rgb=0x087850;
            else if(JavaAssist.KEYWORDS.contains(t))rgb=0x1445C5;
            else if(after<s.length()&&s.charAt(after)=='(')rgb=0x82550B;
            else if(Character.isUpperCase(c))rgb=0x087873;
            else continue;
            doc.setCharacterAttributes(m.start(),t.length(),style(rgb),true);
        }
    }
    private void refreshPosition(){
        int pos=getCaretPosition(),line=lineAt(pos);
        position.setText("行 "+(firstLine+line)+"，列 "+(pos-offset(line)+1)+"    空格 4    Java");
        if(activeCall!=null&&!activeCall.equals(JavaAssist.callAt(getText(),pos))){
            activeCall=null;signature="";feedback.setText("");feedback.setToolTipText(null);
        }
        if(!signature.isEmpty())showSignature();
        else if(!problems.isEmpty()){
            feedback.setForeground(Ui.BAD);
            var p=problems.stream().filter(x->lineAt(x.start())==line).findFirst().orElse(problems.get(0));
            feedback.setText("第 "+(firstLine+lineAt(p.start()))+" 行    "+p.text().split("\n")[0]+"    ·    F8 下一处");
            feedback.setToolTipText(p.text().replace('\n',' '));
        }
        gutter.repaint();
        var h=getHighlighter();
        if(row!=null)h.removeHighlight(row);
        if(match1!=null)h.removeHighlight(match1);
        if(match2!=null)h.removeHighlight(match2);
        String s=getText();
        if(s.isEmpty()||s.length()>60000)return;
        try{
            if(getSelectionStart()==getSelectionEnd())
                row=h.addHighlight(offset(line),Math.min(s.length(),root().getElement(line).getEndOffset()-1),
                        new DefaultHighlighter.DefaultHighlightPainter(Ui.c(0xF3F8FE)));
            int at=pos>0&&"()[]{}".indexOf(s.charAt(pos-1))>=0?pos-1:pos;
            if(at==s.length()||"()[]{}".indexOf(s.charAt(at))<0)return;
            String raw=masked(s);char c=raw.charAt(at);if(c==' ')return;
            int dir=OPEN.indexOf(c)>=0?1:-1,depth=0;
            char other=dir>0?CLOSE.charAt(OPEN.indexOf(c)):OPEN.charAt(CLOSE.indexOf(c));
            for(int i=at;i>=0&&i<s.length();i+=dir){
                char ch=raw.charAt(i);if(ch==c)depth++;
                if(ch==other&&--depth==0){
                    var accent=new DefaultHighlighter.DefaultHighlightPainter(Ui.c(0xB8E2FC));
                    match1=h.addHighlight(at,at+1,accent);match2=h.addHighlight(i,i+1,accent);break;
                }
            }
        }catch(BadLocationException ignored){}
    }
}
