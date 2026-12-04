package ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 메인 메뉴. 픽셀아트는 내부 해상도 320×180 좌표로 배치하고 정수 배율로 확대해 그리며
 * (Nearest-neighbor, 픽셀이 뭉개지지 않게), 한글 글자는 확대된 화면 해상도로 그 위에 그린다.
 */
public class MainMenuPanel extends JPanel {
    static final int W = 320, H = 180;

    /** 메뉴 버튼 하나 (좌표는 내부 해상도 기준) */
    private record Item(String label, String color, boolean enabled, Rectangle box, Runnable action) {}

    private final List<Item> items = new ArrayList<>();
    private Item hover, pressed;

    public MainMenuPanel(Runnable onGame, Runnable onSimulation, Runnable onCompare, Runnable onExit) {
        setBackground(Color.BLACK);
        int bw = 108, bh = 16, x = (W - bw) / 2, y = 78, gap = 21;
        items.add(new Item("게임 하기 (준비 중)", "gray", false, new Rectangle(x, y, bw, bh), onGame));
        items.add(new Item("과제 시뮬레이션", "green", true, new Rectangle(x, y + gap, bw, bh), onSimulation));
        items.add(new Item("알고리즘 비교", "blue", true, new Rectangle(x, y + gap * 2, bw, bh), onCompare));
        items.add(new Item("종료", "red", true, new Rectangle(x, y + gap * 3, bw, bh), onExit));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { setHover(itemAt(e.getPoint())); }
            @Override public void mouseExited(MouseEvent e)  { setHover(null); pressed = null; repaint(); }
            @Override public void mousePressed(MouseEvent e) { pressed = itemAt(e.getPoint()); repaint(); }
            @Override public void mouseReleased(MouseEvent e) {
                Item it = itemAt(e.getPoint());
                Item was = pressed;
                pressed = null;
                repaint();
                if (it != null && it == was && it.enabled()) it.action().run();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private void setHover(Item it) {
        if (it != null && !it.enabled()) it = null;
        if (it == hover) return;
        hover = it;
        setCursor(Cursor.getPredefinedCursor(it != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        repaint();
    }

    // ---- 내부 해상도 ↔ 화면 좌표 ----
    private int scale() { return Math.max(1, Math.min(getWidth() / W, getHeight() / H)); }
    private int offX()  { return (getWidth() - W * scale()) / 2; }
    private int offY()  { return (getHeight() - H * scale()) / 2; }

    private Item itemAt(Point p) {
        int s = scale();
        int ix = Math.floorDiv(p.x - offX(), s), iy = Math.floorDiv(p.y - offY(), s);
        for (Item it : items) if (it.box().contains(ix, iy)) return it;
        return null;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        int s = scale(), ox = offX(), oy = offY();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // 배경
        BufferedImage bg = Assets.get("backgrounds/main_menu_bg.png");
        if (bg != null) g.drawImage(bg, ox, oy, W * s, H * s, null);
        else { g.setColor(new Color(20, 24, 52)); g.fillRect(ox, oy, W * s, H * s); }

        // 로고
        BufferedImage logo = Assets.get("ui/logo.png");
        if (logo != null) g.drawImage(logo, ox + (W - logo.getWidth()) / 2 * s, oy + 10 * s,
                logo.getWidth() * s, logo.getHeight() * s, null);

        // 버튼 뒤 반투명 판
        Rectangle first = items.get(0).box(), last = items.get(items.size() - 1).box();
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(ox + (first.x - 6) * s, oy + (first.y - 5) * s, (first.width + 12) * s,
                (last.y + last.height - first.y + 10) * s);

        // 버튼
        for (Item it : items) {
            boolean down = it == pressed && it.enabled();
            String name = "ui/button_" + it.color() + (down || it == hover ? "_pressed" : "") + ".png";
            drawThreeSlice(g, Assets.get(name), it.box(), s, ox, oy, it.color());
        }

        // 글자 (화면 해상도)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(uiFont(Font.BOLD, 7 * s));
        FontMetrics fm = g.getFontMetrics();
        for (Item it : items) {
            Rectangle b = it.box();
            boolean down = it == pressed && it.enabled();
            int tx = ox + b.x * s + (b.width * s - fm.stringWidth(it.label())) / 2;
            int ty = oy + b.y * s + (b.height * s + fm.getAscent() - fm.getDescent()) / 2 + (down ? s : 0) - s;
            g.setColor(new Color(0, 0, 0, 150));
            g.drawString(it.label(), tx + s / 2 + 1, ty + s / 2 + 1);
            g.setColor(it.enabled() ? Color.WHITE : new Color(190, 190, 200));
            g.drawString(it.label(), tx, ty);
        }

        g.setFont(uiFont(Font.PLAIN, 4 * s));
        g.setColor(new Color(220, 220, 235, 200));
        String foot = "공항 이착륙 시뮬레이션 · Baseline vs LRU";
        g.drawString(foot, ox + (W * s - g.getFontMetrics().stringWidth(foot)) / 2, oy + (H - 4) * s);
        g.dispose();
    }

    /** 44×14 버튼 이미지를 좌우 4px은 그대로, 가운데만 늘려서 원하는 폭으로 그린다 */
    private static void drawThreeSlice(Graphics2D g, BufferedImage img, Rectangle b, int s, int ox, int oy, String color) {
        int x = ox + b.x * s, y = oy + b.y * s, w = b.width * s, h = b.height * s;
        if (img == null) {
            g.setColor(switch (color) {
                case "green" -> new Color(84, 186, 96);
                case "blue" -> new Color(70, 130, 220);
                case "red" -> new Color(226, 64, 56);
                default -> new Color(120, 124, 140);
            });
            g.fillRect(x, y, w, h);
            return;
        }
        int e = 4, iw = img.getWidth(), ih = img.getHeight();
        g.drawImage(img, x, y, x + e * s, y + h, 0, 0, e, ih, null);
        g.drawImage(img, x + e * s, y, x + w - e * s, y + h, e, 0, iw - e, ih, null);
        g.drawImage(img, x + w - e * s, y, x + w, y + h, iw - e, 0, iw, ih, null);
    }

    static Font uiFont(int style, int size) {
        for (String name : new String[]{"Malgun Gothic", "맑은 고딕", "AppleSDGothicNeo", "NanumGothic"}) {
            Font f = new Font(name, style, size);
            if (!f.getFamily().equals(Font.DIALOG)) return f;
        }
        return new Font(Font.DIALOG, style, size);
    }

    @Override public Dimension getPreferredSize() { return new Dimension(W * 4, H * 4); }
}
