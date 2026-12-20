import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;

/**
 * 카드 한 장을 표시한다. 서버는 카드 코드만 보내고 클라이언트가 그림을 찾는다.
 * 앞면은 Adrian Kennard의 SVG Playing Cards, 뒷면은 AustinGabriel의 공개 덱을 사용한다.
 * 이미지 출처와 CC0 링크는 cards/SOURCES.txt에 정리했다.
 */
public final class CardView extends JLabel {
    private static final long serialVersionUID = 1L;
    private static final Map<String, Image> images = new HashMap<>();
    private final boolean privateCard;
    private transient Card card;

    public CardView(boolean privateCard) {
        this.privateCard = privateCard;
        showCard(null);
    }

    public void showCard(Card value) {
        card = value;
        // 마우스를 카드 위에 올리면 한글로도 확인할 수 있다.
        setText(card == null ? (privateCard ? "?" : "-") : card.toString());
        setToolTipText(card == null ? null : card.toString());
        repaint();
    }

    // Eclipse와 JAR는 클래스 경로를 사용한다. javac만 사용한 경우에는 소스 폴더도 확인한다.
    private static BufferedImage readImage(String name) throws IOException {
        String path = "cards/" + name + ".png";
        try (InputStream file = CardView.class.getResourceAsStream("/" + path)) {
            if (file != null) return ImageIO.read(file);
        }
        Path local = Path.of("src", path);
        if (!Files.isRegularFile(local)) local = Path.of(path);
        return ImageIO.read(local.toFile());
    }

    // 화면에 그릴 때마다 PNG를 읽지 않도록 한 번 읽은 그림과 축소본을 재사용한다.
    private static Image image(String name, int width) {
        if (!images.containsKey(name)) {
            try {
                images.put(name, readImage(name));
            } catch (IOException e) {
                System.err.println("카드 파일을 확인하세요. src/cards/" + name + ".png");
                images.put(name, null);
            }
        }
        Image original = images.get(name);
        if (original == null || width > 200) return original;
        int size = width <= 50 ? 40 : width <= 100 ? 80 : 160;
        String key = name + "_" + size;
        if (!images.containsKey(key)) {
            Image scaled = original.getScaledInstance(size, -1, Image.SCALE_AREA_AVERAGING);
            images.put(key, new ImageIcon(scaled).getImage());
        }
        return images.get(key);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(getWidth() / 100.0, getHeight() / 144.0);
        draw(g, card, privateCard, false);
        g.dispose();
    }

    // 100 × 140을 기준으로 그린 뒤 테이블 크기에 맞춰 확대·축소한다.
    static void draw(Graphics2D g, Card c, boolean back, boolean small) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        if (c == null && !back) {
            g.setColor(new Color(0, 22, 22, 52));
            g.fillRoundRect(1, 1, 98, 138, 12, 12);
            g.setColor(new Color(226, 255, 231, 83));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{4, 6}, 0));
            g.drawRoundRect(1, 1, 98, 138, 12, 12);
            suit(g, 'D', 50, 70, 13);
            return;
        }
        g.setColor(new Color(0, 9, 11, 88));
        g.fillRoundRect(0, 4, 100, 140, 12, 12);

        // 예를 들어 하트 킹은 H13.png, 패를 공개하기 전 상대 카드는 back.png이다.
        String name = c == null ? "back" : c.toWire();
        int width = (int) Math.round(100 * g.getTransform().getScaleX());
        Image picture = image(name, small && c != null ? 320 : width);
        if (picture == null) {
            drawFallback(g, c);
        } else if (small && c != null) {
            // 쇼다운에서 상대 카드는 작으므로 원본 왼쪽 위의 숫자와 무늬를 확대해서 보여준다.
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, 100, 140, 12, 12);
            g.drawImage(picture, 25, 5, 75, 135, 9, 7, 63, 148, null);
        } else {
            g.drawImage(picture, 0, 0, 100, 140, null);
        }
    }

    // 이미지 파일이 누락되어도 카드 값과 무늬는 확인할 수 있게 한다.
    private static void drawFallback(Graphics2D g, Card c) {
        g.setColor(c == null ? new Color(0x98273f) : Color.WHITE);
        g.fillRoundRect(0, 0, 100, 140, 12, 12);
        if (c == null) return;
        g.setColor(c.isRed() ? new Color(0xc2233a) : Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 44));
        String rank = c.getRankText();
        g.drawString(rank, (100 - g.getFontMetrics().stringWidth(rank)) / 2, 56);
        suit(g, c.getSuit(), 50, 98, 46);
    }

    /** 중심 좌표와 크기를 받아 하트, 다이아몬드, 클럽, 스페이드를 그린다. */
    static void suit(Graphics2D canvas, char shape, double x, double y, double size) {
        Graphics2D g = (Graphics2D) canvas.create();
        g.translate(x, y);
        g.scale(size / 100, size / 100);
        Path2D.Double p = new Path2D.Double();
        if (shape == 'D') {
            p.moveTo(0, -54);
            p.lineTo(41, 0);
            p.lineTo(0, 54);
            p.lineTo(-41, 0);
        } else if (shape == 'H') {
            p.moveTo(0, 47);
            p.curveTo(-15, 29, -50, 8, -50, -19);
            p.curveTo(-50, -49, -16, -58, 0, -31);
            p.curveTo(16, -58, 50, -49, 50, -19);
            p.curveTo(50, 8, 15, 29, 0, 47);
        } else {
            if (shape == 'C') {
                g.fillOval(-24, -49, 48, 50);
                g.fillOval(-49, -13, 51, 48);
                g.fillOval(-2, -13, 51, 48);
            } else {
                p.moveTo(0, -53);
                p.curveTo(-14, -33, -48, -12, -48, 10);
                p.curveTo(-48, 39, -14, 43, 0, 20);
                p.curveTo(14, 43, 48, 39, 48, 10);
                p.curveTo(48, -12, 14, -33, 0, -53);
                g.fill(p);
                p.reset();
            }
            p.moveTo(-6, -4);
            p.quadTo(-3, 32, -22, 49);
            p.lineTo(22, 49);
            p.quadTo(3, 32, 6, -4);
        }
        p.closePath();
        g.fill(p);
        g.dispose();
    }

}
