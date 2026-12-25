import java.awt.*;
import javax.swing.event.DocumentEvent;
import javax.swing.text.*;

/** Keep Java source on the same grid regardless of syntax or edit boundaries. */
final class CodeEditorKit extends StyledEditorKit {
    @Override public ViewFactory getViewFactory(){
        ViewFactory standard=super.getViewFactory();
        return element->AbstractDocument.ContentElementName.equals(element.getName())
                ?new CodeLabel(element):standard.create(element);
    }

    private static final class CodeLabel extends LabelView {
        CodeLabel(Element element){super(element);}
        @Override protected void checkPainter(){
            if(getGlyphPainter()!=null)return;
            // Leave complex text, input method composition and literal tabs to Swing.
            if(!getAttributes().isDefined(StyleConstants.ComposedTextAttribute)){
                Segment s=getText(getStartOffset(),getEndOffset());
                for(int i=0;i<s.count;i++){
                    char c=s.array[s.offset+i];
                    if(c!='\n'&&(c<' '||c>'~')){super.checkPainter();return;}
                }
                setGlyphPainter(GRID);
            }else super.checkPainter();
        }
        @Override public void insertUpdate(DocumentEvent e,Shape a,ViewFactory f){
            setGlyphPainter(null);super.insertUpdate(e,a,f);
        }
        @Override public void removeUpdate(DocumentEvent e,Shape a,ViewFactory f){
            setGlyphPainter(null);super.removeUpdate(e,a,f);
        }
    }

    // At 150% DPI a 14-pixel glyph is 9 1/3 Swing units. Rounding each styled
    // run independently makes identical lines drift apart as the user types.
    private static final GlyphView.GlyphPainter GRID=new GlyphView.GlyphPainter(){
        private FontMetrics metrics(GlyphView v){
            return v.getContainer().getFontMetrics(v.getFont());
        }
        private int cell(GlyphView v){return Math.max(1,metrics(v).charWidth('0'));}
        private int end(GlyphView v){
            // The paragraph terminator (including the implicit final one) has no ink.
            return Math.min(v.getEndOffset(),v.getElement().getParentElement().getEndOffset()-1);
        }
        @Override public float getHeight(GlyphView v){return metrics(v).getHeight();}
        @Override public float getAscent(GlyphView v){return metrics(v).getAscent();}
        @Override public float getDescent(GlyphView v){return metrics(v).getDescent();}
        @Override public float getSpan(GlyphView v,int start,int stop,TabExpander tabs,float x){
            return Math.max(0,Math.min(stop,end(v))-start)*cell(v);
        }
        @Override public int getBoundedPosition(GlyphView v,int start,float x,float len){
            int count=(int)(len/cell(v));
            return count>=end(v)-start?v.getEndOffset():start+count;
        }
        @Override public Shape modelToView(GlyphView v,int pos,Position.Bias bias,Shape area)
                throws BadLocationException{
            if(pos<v.getStartOffset()||pos>v.getEndOffset())throw new BadLocationException("column",pos);
            Rectangle r=area.getBounds();
            r.x+=(Math.min(pos,end(v))-v.getStartOffset())*cell(v);
            r.width=0;
            return r;
        }
        @Override public int viewToModel(GlyphView v,float x,float y,Shape area,Position.Bias[] bias){
            bias[0]=Position.Bias.Forward;
            int column=Math.round((x-area.getBounds().x)/cell(v));
            return Math.min(end(v),v.getStartOffset()+Math.max(0,column));
        }
        @Override public void paint(GlyphView v,Graphics g,Shape area,int start,int stop){
            Rectangle r=area.getBounds(),clip=g.getClipBounds();
            int w=cell(v),base=v.getStartOffset();
            stop=Math.min(stop,end(v));
            if(clip!=null){
                start=Math.max(start,base+(clip.x-r.x)/w-1);
                stop=Math.min(stop,base+(clip.x+clip.width-r.x)/w+2);
            }
            if(stop<=start)return;
            Segment s=v.getText(start,stop);
            int x=r.x+(start-base)*w,y=r.y+metrics(v).getAscent()+metrics(v).getLeading();
            g.setFont(v.getFont());
            for(int i=s.offset;i<s.offset+s.count;i++,x+=w)
                if(s.array[i]!=' ')g.drawChars(s.array,i,1,x,y);
        }
    };
}
