import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/** 게임 화면에서 공통으로 사용하는 색상과 Swing 부품. */
final class TableStyle {
    static final Color BACK = new Color(0x0b131c);
    static final Color PANEL = new Color(0x15212d);
    static final Color LINE = new Color(0x2a3a48);
    static final Color TEXT = new Color(0xeff5f8);
    static final Color MUTED = new Color(0xacbdc9);
    static final Color MINT = new Color(0x69e5bc);
    static final Color GOLD = new Color(0xffce76);
    static final Color RED = new Color(0xff8581);

    static JLabel label(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Dialog", Font.BOLD, size)); l.setForeground(color);
        return l;
    }

    static JPanel row(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D pen = (Graphics2D)g.create();
                pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pen.setColor(PANEL);
                pen.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                pen.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    static JTextField input(String text, int width) {
        JTextField f = new JTextField(text);
        f.setFont(new Font("Dialog", Font.PLAIN, 14));
        f.setPreferredSize(new Dimension(width, 35));
        f.setBackground(BACK);
        f.setForeground(TEXT);
        f.setCaretColor(MINT);
        f.setSelectionColor(MINT);
        f.setSelectedTextColor(BACK);
        f.setDisabledTextColor(MUTED);
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        return f;
    }

    static JButton button(String text, Color fill, int width) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D pen = (Graphics2D)g.create();
                pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Color bg = !isEnabled() ? new Color(0x1f2e3b) : getModel().isPressed() ? fill.darker()
                        : getModel().isRollover() ? fill.brighter() : fill;
                int w = getWidth(), h = getHeight();
                pen.setColor(bg);
                pen.fillRoundRect(0, 0, w, h, 14, 14);
                Color fg = !isEnabled() ? new Color(0x8296a6) : fill == LINE ? TEXT : BACK;
                pen.setColor(fg);
                if (isFocusOwner()) pen.drawRoundRect(3, 3, w-7, h-7, 10, 10);
                FontMetrics m = pen.getFontMetrics();
                pen.drawString(getText(), (w-m.stringWidth(getText()))/2, (h+m.getAscent()-m.getDescent())/2);
                pen.dispose();
            }
        };
        b.setPreferredSize(new Dimension(width, 35));
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFont(new Font("Dialog", Font.BOLD, 14));
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static JScrollPane history(JTextArea area) {
        area.setBackground(PANEL);
        area.setForeground(new Color(0xd2dfe6));
        area.setSelectionColor(MINT);
        area.setSelectedTextColor(BACK);
        area.setFont(new Font("Dialog", Font.PLAIN, 14));
        area.setMargin(new Insets(8, 12, 10, 10));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(null);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        sp.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() { thumbColor = LINE; trackColor = PANEL; }
            @Override protected JButton createIncreaseButton(int i) {
                JButton hidden = new JButton();
                hidden.setPreferredSize(new Dimension(0, 0));
                return hidden;
            }
            @Override protected JButton createDecreaseButton(int i) { return createIncreaseButton(i); }
        });
        return sp;
    }

    // 채팅과 판 결과는 같은 공간을 쓰며 선택한 탭에 밑줄을 긋는다.
    static void tabs(JTabbedPane pane) {
        pane.setBackground(PANEL); pane.setFont(new Font("Dialog", Font.BOLD, 14));
        pane.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                contentBorderInsets = new Insets(3, 0, 0, 0);
                tabAreaInsets = new Insets(0, 0, 0, 0);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
            }
            @Override protected int calculateTabWidth(int place, int index, FontMetrics fm) {
                return Math.max(80, (tabPane.getWidth()-4)/2);
            }
            @Override protected int calculateTabHeight(int place, int index, int height) { return 39; }
            @Override protected void paintTab(Graphics g, int placement, Rectangle[] boxes, int i,
                    Rectangle icon, Rectangle text) {
                Rectangle b = boxes[i];
                boolean selected = tabPane.getSelectedIndex() == i;
                g.setColor(selected?MINT:MUTED);
                g.setFont(tabPane.getFont());
                String title = tabPane.getTitleAt(i);
                g.drawString(title, b.x+(b.width-g.getFontMetrics().stringWidth(title))/2, b.y+25);
                g.setColor(selected?MINT:LINE);
                g.fillRect(b.x, b.y+b.height-2, b.width, 2);
            }
            @Override protected void paintContentBorder(Graphics g, int side, int selected) { }
        });
    }

    static Icon logo() {
        return new Icon() {
            public int getIconHeight() {return 34; }
            public int getIconWidth() {return 38; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D pen = (Graphics2D)g.create();
                pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pen.setColor(GOLD);
                CardView.suit(pen,'S', x+16, y+17, 31);
                pen.dispose();
            }
        };
    }
}
