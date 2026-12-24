import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.border.*;

/** Sidebar actions keep native button semantics, including tab focus and keyboard activation. */
final class SidebarActions extends Ui {
    SidebarActions(Runnable exam, Runnable random) {
        super(new GridLayout(1, 2, 9, 0));
        setBackground(WHITE);
        setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), pad(10, 11, 10, 11)));
        add(action("模拟考试", Glyph.CLOCK, exam));
        add(action("随机一题", Glyph.SHUFFLE, random));
    }

    static JPanel header(JLabel progress, Runnable help, Runnable reset) {
        JPanel intro = box(new GridLayout(2, 1), WHITE);
        JPanel title = box(new BorderLayout(), WHITE);
        title.add(label("ALG", 22, true, BLUE));
        title.add(action("使用说明", Glyph.BOOK, help), BorderLayout.EAST);
        JPanel records = box(new BorderLayout(), WHITE);
        records.add(progress);
        JButton clear = action("", Glyph.TRASH, reset);
        clear.setToolTipText("清空全部记录");
        clear.getAccessibleContext().setAccessibleName("清空全部记录");
        records.add(clear, BorderLayout.EAST);
        intro.add(title);
        intro.add(records);
        return intro;
    }

    private static JButton action(String title, Glyph glyph, Runnable action) {
        boolean main = glyph == Glyph.CLOCK, random = glyph == Glyph.SHUFFLE;
        boolean prominent = main || random, reset = glyph == Glyph.TRASH;
        Color normal = main ? BLUE : random ? c(0xE7F1FC) : WHITE;
        Color hover = main ? c(0x1B5999) : random ? c(0xD9EAFD) : reset ? c(0xFFF0EE) : PALE;
        Color pressed = main ? c(0x154879) : reset ? c(0xFCE0DC) : c(0xCFE4FA);
        JButton button = new JButton(title, glyph) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                ButtonModel model = getModel();
                boolean down = model.isArmed() && model.isPressed();
                g.setColor(down ? pressed : model.isRollover() ? hover : normal);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (isFocusOwner()) {
                    g.setColor(main ? WHITE : reset ? BAD : BLUE);
                    g.drawRoundRect(2, 2, getWidth()-5, getHeight()-5, 7, 7);
                }
                super.paintComponent(g);
                g.dispose();
            }
        };
        button.setFont(readable(title, prominent ? 14 : 13, prominent));
        button.setPreferredSize(new Dimension(prominent ? 120 : reset ? 30 : 82, prominent ? 37 : 28));
        button.setIconTextGap(prominent ? 7 : 5);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(pad(0, 2, 1, 2));
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setForeground(main ? WHITE : random ? c(0x1C5D9F) : GRAY);
        if (!prominent) button.getModel().addChangeListener(e ->
            button.setForeground(button.getModel().isRollover() ? (reset ? BAD : BLUE) : GRAY));
        button.addActionListener(e -> action.run());
        return button;
    }

    private enum Glyph implements Icon {
        CLOCK, SHUFFLE, BOOK, TRASH;
        public int getIconWidth() { return this == CLOCK || this == SHUFFLE ? 18 : 16; }
        public int getIconHeight() { return getIconWidth(); }

        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(getIconWidth() / 20.0, getIconHeight() / 20.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(1.65f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c.getForeground());
            var p = new Path2D.Float();
            switch (this) {
                case CLOCK -> {
                    g.draw(new Ellipse2D.Float(2, 2, 16, 16));
                    p.moveTo(10, 5.5); p.lineTo(10, 10); p.lineTo(13.5, 12);
                }
                case SHUFFLE -> {
                    p.moveTo(1.8, 5); p.curveTo(5, 5, 6, 5.5, 8, 8);
                    p.moveTo(12, 12); p.curveTo(14, 15, 15, 15, 18, 15);
                    p.moveTo(1.8, 15); p.curveTo(10, 15, 9, 5, 18, 5);
                    for (int h : new int[]{5, 15}) {
                        p.moveTo(15.5, h-2.5); p.lineTo(18, h); p.lineTo(15.5, h+2.5);
                    }
                }
                case BOOK -> {
                    p.moveTo(10, 5); p.quadTo(6, 2.5, 1.5, 3.5); p.lineTo(1.5, 15);
                    p.quadTo(6, 14, 10, 16.5); p.quadTo(14, 14, 18.5, 15); p.lineTo(18.5, 3.5);
                    p.quadTo(14, 2.5, 10, 5); p.lineTo(10, 16.5);
                }
                case TRASH -> {
                    g.drawLine(3, 5, 17, 5); g.drawLine(8, 2, 12, 2);
                    p.moveTo(5, 5); p.lineTo(6, 17); p.lineTo(14, 17); p.lineTo(15, 5);
                    g.drawLine(8, 8, 8, 14); g.drawLine(12, 8, 12, 14);
                }
            }
            g.draw(p);
            g.dispose();
        }
    }
}
