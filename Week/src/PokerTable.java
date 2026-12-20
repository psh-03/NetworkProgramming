import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.JPanel;

/** 테이블을 그린다. 승패나 칩 계산은 하지 않고 서버에서 받은 값만 사용한다. */
public final class PokerTable extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int W = 624, H = 500;
    private static final Color GOLD = new Color(0xffd17c);
    private static final Color MINT = new Color(0x63f2c6);
    private static final Color DARK = new Color(0x101b24);
    private static final Color FAINT = new Color(0xb2ccc6);
    private static final Color[] BADGES = {
        new Color(0x316e68), new Color(0x635197), new Color(0x9f4b44),
        new Color(0xa16b34), new Color(0x305f8a), new Color(0x796276)
    };
    private final CardView[] board, hand;
    private transient GameState state;
    private transient HandResult result = HandResult.empty();
    private int me;
    private static final TexturePaint CLOTH = makeCloth();

    public PokerTable(CardView[] board, CardView[] hand) {
        this.board = board;
        this.hand = hand;
        setLayout(null); // 크기가 바뀔 때 doLayout에서 카드 위치를 다시 계산한다.
        setOpaque(false);
        for (CardView c : board) add(c);
        for (CardView c : hand) add(c);
    }

    public void update(GameState s, int myId) {
        state = s;
        me = myId;
        boolean playing = s != null && !s.phase.equals("WAITING");
        for (int i = 0; i < board.length; i++) {
            board[i].showCard(playing && i < s.board.size() ? s.board.get(i) : null);
            board[i].setVisible(playing);
        }
        boolean waiting = s != null && s.find(myId) != null && s.find(myId).status().equals("WAIT");
        for (CardView c : hand) c.setVisible(playing && !waiting);
        if (s == null || s.running() || !playing) result = HandResult.empty();
        repaint();
    }

    public void showResult(HandResult r) { result = r; repaint(); }

    private double scale() { return Math.min(getWidth() / (double)W, getHeight() / (double)H); }
    @Override public void doLayout() {
        for (int i = 0; i < board.length; i++) place(board[i], 104+i*85, 184, 76);
        for (int i = 0; i < hand.length; i++) place(hand[i], 226+i*91, 312, 81);
    }
    private void place(CardView c, int x, int y, int width) {
        double k = scale();
        c.setBounds((int)Math.round(getWidth()/2.0 + (x-W/2)*k),
                (int)Math.round(getHeight()/2.0 + (y-H/2)*k),
                (int)Math.round(width*k), (int)Math.round(width*1.44*k));
    }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        double k = scale();
        g.translate((getWidth()-W*k)/2, (getHeight()-H*k)/2);
        g.scale(k, k);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawFelt(g);
        if (state == null || state.phase.equals("WAITING")) drawWaiting(g);
        else {
            drawPot(g);
            if (!hand[0].isVisible()) center(g,"다음 판부터 참가합니다", 312, 371, 15, Color.WHITE);
        }
        if (state != null) drawPlayers(g);
        g.dispose();
    }

    // 작은 명암 차이로 펠트 표면의 결을 표현한다. 텍스처는 최초 한 번만 만든다.
    private static TexturePaint makeCloth() {
        BufferedImage tile = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(37);
        for (int y = 0; y<80; y++) for (int x = 0; x<80; x++) {
            int alpha = random.nextInt(17);
            tile.setRGB(x, y, (alpha << 24) | (random.nextBoolean() ? 0x00170f : 0x86d5aa));
        }
        return new TexturePaint(tile, new Rectangle(0, 0, 80, 80));
    }

    private static void drawFelt(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRoundRect(6, 54, 612, 411, 372, 372);
        g.setPaint(new GradientPaint(0, 46, new Color(0x886548), 0, 452, new Color(0x45342e)));
        g.fillRoundRect(6, 44, 612, 410, 370, 370);
        g.setColor(new Color(0xc49962));
        g.drawRoundRect(6, 44, 612, 410, 370, 370);
        g.setPaint(new GradientPaint(0, 45, new Color(0x393940), 0, 380, new Color(0x171d23)));
        g.fillRoundRect(10, 48, 604, 402, 362, 362);
        g.setColor(new Color(0x0a1b1f));
        g.fillRoundRect(20, 58, 584, 382, 342, 342);
        Shape felt = new RoundRectangle2D.Double(24, 62, 576, 374, 334, 334);
        g.setPaint(new RadialGradientPaint(312, 219, 305, new float[]{0, .65f, 1},
                new Color[]{new Color(0x198465), new Color(0x0b604c), new Color(0x05362f)}));
        g.fill(felt);
        g.setPaint(CLOTH);
        g.fill(felt);
        g.setColor(new Color(0xc9a266));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(felt);
        g.setColor(new Color(255, 235, 187, 69));
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(42, 80, 540, 338, 298, 298);
        // 양쪽의 흐린 무늬는 공용 카드 영역과 구분한다.
        g.setColor(new Color(200, 255, 221, 44));
        CardView.suit(g,'S', 71, 239, 23);
        CardView.suit(g,'S', 553, 239, 23);
    }

    private void drawWaiting(Graphics2D g) {
        for (int i = -1; i <= 1; i++) {
            Graphics2D card = (Graphics2D)g.create();
            card.translate(312 + i*38, 217 + Math.abs(i)*7);
            card.rotate(Math.toRadians(15*i));
            card.scale(.68, .68);
            card.translate(-50, -70);
            CardView.draw(card, null, true, false);
            card.dispose();
        }
        center(g,"TEXAS HOLD'EM", 312, 309, 23, new Color(0xffe1a4));
        String hint = state == null ? "닉네임을 입력하고 접속하세요" :
                state.seats.size()<2 ? "다른 참가자를 기다리는 중" :
                state.hostId == me ? "게임을 시작할 수 있습니다" : "방장의 시작을 기다리는 중";
        center(g, hint, 312, 338, 14, new Color(0xd3eae1));
    }

    private void drawPot(Graphics2D g) {
        String text = "판돈   " + number(state.pot);
        boolean settled = result.handNumber() > 0;
        if (settled) {
            int count = 0;
            for (HandResult.Entry e : result.entries()) {
                if (e.award() > 0) {
                    count++;
                    text = shorten(e.nickname(), 7)+" 승리  ·  "+HandEvaluator.categoryName(e.category());
                    if (e.category() == -1) text = shorten(e.nickname(), 7)+"  ·  폴드 승리";
                }
            }
            if (count > 1) text = count+"명에게 팟 분배";
        }
        g.setFont(font(17));
        int w = g.getFontMetrics().stringWidth(text) + 64;
        g.setColor(new Color(2, 39, 33, 205));
        g.fillRoundRect(312-w/2, 128, w, 40, 40, 40);
        chip(g, 334-w/2, 148, 10);
        center(g, text, 324, 148, 17, settled ? GOLD : Color.WHITE);
    }

    // 내 자리는 항상 아래다. 나머지 좌석은 서버의 접속 순서를 유지한다.
    private void drawPlayers(Graphics2D g) {
        int n = state.seats.size();
        int mine = 0;
        for (int i = 0; i<n; i++) if (state.seats.get(i).id() == me) mine = i;
        int top = n <= 4 ? n-1 : n-3;
        for (int i = 0; i<n; i++) {
            GameState.Seat seat = state.seats.get((mine+i)%n);
            int x = 312, y = 462;
            if (n >= 5 && (i == 1 || i == n-1)) {
                x = i == 1?88:536;
                y = 392;
            } else if (i > 0) {
                int j = n >= 5 ? i-2 : i-1;
                x = top == 1 ? 312 : top == 2 ? 173+278*j : 103+209*j;
                y = 85;
            }
            drawSeat(g, seat, x, y);
        }
    }

    private void drawSeat(Graphics2D g, GameState.Seat s, int x, int y) {
        boolean own = s.id() == me, active = s.id() == state.turnId;
        boolean out = s.status().equals("FOLD") || s.status().equals("LEFT");
        // 진행 중에는 상대의 카드 정보가 없다. 쇼다운 결과에 실제 패가 포함된 경우에만 뒤집는다.
        HandResult.Entry revealed = null;
        for (HandResult.Entry e:result.entries()) if (e.id() == s.id()) revealed = e;
        boolean won = revealed != null && revealed.award() > 0;
        if (!own && !out && (state.running() && !s.status().equals("WAIT") && !s.status().equals("OUT")
 || revealed != null && !revealed.hand().isEmpty())) {
            for (int i = 0; i<2; i++) {
                Card c = revealed == null || revealed.hand().isEmpty() ? null : revealed.hand().get(i);
                Graphics2D pic = (Graphics2D)g.create();
                pic.translate(x+(i == 0?-19:19), y-52);
                pic.rotate(Math.toRadians(i == 0?-7:7));
                pic.scale(.36, .36);
                pic.translate(-50, -70);
                CardView.draw(pic, c, true, true);
                pic.dispose();
            }
        }
        Graphics2D p = (Graphics2D)g.create();
        p.translate(x, y);
        Color edge = active?MINT:won?GOLD:own?new Color(0x9eb0bc):new Color(0x42535b);
        if (active || won) {
            p.setColor(active?new Color(87, 255, 191, 55):new Color(255, 202, 97, 65));
            p.fillRoundRect(-83, -32, 166, 64, 37, 37);
        }
        p.setColor(new Color(0, 0, 0, 83));
        p.fillRoundRect(-78, -23, 156, 55, 28, 28);
        p.setColor(active?new Color(0x113934):DARK);
        p.fillRoundRect(-78, -27, 156, 54, 28, 28);
        p.setColor(edge);
        p.setStroke(new BasicStroke(active || won?2.4f:1.2f));
        p.drawRoundRect(-78, -27, 156, 54, 28, 28);
        p.setColor(out?new Color(0x34414a):BADGES[(s.id()-1)%BADGES.length]);
        p.fillOval(-70, -19, 38, 38);
        center(p, own?"나":shorten(s.nickname(), 1), -51, 0, 15, Color.WHITE);
        String role = s.id() == state.smallBlindId ? "SB" : s.id() == state.bigBlindId ? "BB" : "";
        if (s.id() == state.dealerId) role = role.isEmpty()?"D":"D·"+role;
        if (role.isEmpty() && s.id() == state.hostId) role = "방장";
        p.setFont(font(13));
        p.setColor(out?FAINT:Color.WHITE);
        int nameWidth = role.isEmpty()?90:79-p.getFontMetrics().stringWidth(role);
        String name = s.nickname();
        for (int len = name.length()-1; len > 0 && p.getFontMetrics().stringWidth(name) > nameWidth; len--) {
            name = shorten(s.nickname(), len);
        }
        p.drawString(name, -23, -5);
        if (!role.isEmpty()) {
            int width = p.getFontMetrics().stringWidth(role)+8;
            p.setColor(GOLD);
            p.fillRoundRect(70-width, -20, width, 17, 10, 10);
            center(p, role, 70-width/2, -12, 11, DARK);
        }
        chip(p, -16, 11, 7);
        p.setColor(out?FAINT:GOLD);
        p.setFont(font(s.chips() > 999?13:14));
        p.drawString(number(s.chips()), -5, 16);
        String status = switch (s.status()) {
            case "FOLD" -> "폴드";
            case "ALLIN" -> "올인";
            case "WAIT" -> "대기";
            case "OUT" -> "탈락";
            case "LEFT" -> "퇴장";
            default -> active ? "차례" : won ? "승리" : "";
        };
        center(p, status, 52, 10, 12, won?GOLD:active?MINT:FAINT);
        p.dispose();
    }

    static String number(int chips) { return String.format(java.util.Locale.US,"%,d", chips); }
    private static String shorten(String name, int n) {
        return name.length() <= n ? name : n == 1 ? name.substring(0, 1) : name.substring(0, n)+"…";
    }
    private static Font font(int size) { return new Font("Dialog", Font.BOLD, size); }
    private static void center(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(font(size));
        g.setColor(color);
        FontMetrics m = g.getFontMetrics();
        g.drawString(text, x-m.stringWidth(text)/2, y+(m.getAscent()-m.getDescent())/2);
    }
    private static void chip(Graphics2D g, int x, int y, int r) {
        g.setColor(GOLD);
        g.fillOval(x-r, y-r, r*2, r*2);
        g.setColor(new Color(0xb47432));
        for (int i = 0; i<360; i+=60) g.fillArc(x-r, y-r, r*2, r*2, i, 24);
        g.setColor(new Color(0xffeab7));
        g.fillOval(x-r+2, y-r+2, 2*r-4, 2*r-4);
        g.setColor(new Color(0xd89139));
        g.fillOval(x-r+3, y-r+3, 2*r-6, 2*r-6);
    }
}
