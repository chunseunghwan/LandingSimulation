package pixeltower.render;

import java.util.List;

/**
 * 긴 텍스트의 스크롤 위치 계산 (libGDX 비의존 → JUnit 검사).
 * 화면에는 [first, lastExclusive) 줄만 그리므로 4만 줄이어도 프레임이 떨어지지 않는다.
 * 위치는 항상 [0, max(0, 줄 수 − 보이는 줄 수)] 안으로 고정.
 */
public class TextScrollModel {
    private List<String> lines;
    private int visible;
    private int first;

    public TextScrollModel(List<String> lines, int visibleLines) {
        this.lines = lines;
        this.visible = Math.max(1, visibleLines);
    }

    public void setLines(List<String> lines) {
        this.lines = lines;
        clamp();
    }

    public void setVisibleLines(int n) {
        visible = Math.max(1, n);
        clamp();
    }

    public void scrollBy(int delta) { first += delta; clamp(); }
    /** dir = +1 아래로 한 화면, −1 위로 한 화면 */
    public void page(int dir)       { scrollBy(dir * visible); }
    public void toTop()             { first = 0; }
    public void toBottom()          { first = maxFirst(); }
    /** 스크롤바 드래그: 0.0(맨 위) ~ 1.0(맨 아래) */
    public void setFraction(double f) {
        first = (int) Math.round(Math.max(0, Math.min(1, f)) * maxFirst());
    }

    public int first()         { return first; }
    public int lastExclusive() { return Math.min(lines.size(), first + visible); }
    public int size()          { return lines.size(); }
    public int visibleLines()  { return visible; }
    public String line(int i)  { return lines.get(i); }
    /** 스크롤 위치 비율 (스크롤바 손잡이 위치) */
    public double fraction()   { return maxFirst() == 0 ? 0 : (double) first / maxFirst(); }

    private int maxFirst() { return Math.max(0, lines.size() - visible); }
    private void clamp()   { first = Math.max(0, Math.min(first, maxFirst())); }
}
