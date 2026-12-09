package pixeltower.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pixeltower.sim.QueueHistory;

/**
 * 두 공항의 (착륙 + 이륙) 대기 수 추이 선 그래프. 세로축 최대값은 두 기록 중 큰 값에 맞춘다.
 * 선은 점 사이를 세로 막대로 이어 그린다 (1px 흰 텍스처를 늘려 쓰므로 별도 선 그리기 도구가 필요 없다).
 */
public class LineGraph {
    public static final Color BASELINE = new Color(0.4f, 0.65f, 1f, 1f);
    public static final Color LRU = new Color(0.45f, 0.95f, 0.5f, 1f);
    private static final Color BG = new Color(0.04f, 0.06f, 0.1f, 1f);
    private static final Color GRID = new Color(0.14f, 0.18f, 0.26f, 1f);

    /** 세로축 최대값 (두 기록 중 최대, 최소 1) */
    public static int axisMax(QueueHistory a, QueueHistory b) {
        return Math.max(1, Math.max(a.max(), b.max()));
    }

    /** @param capacity 가로축 길이(단위 시간 수). 기록이 더 길어지면 기록 길이에 맞춘다 */
    public void draw(SpriteBatch batch, Texture white, QueueHistory a, QueueHistory b, int capacity,
                     float x, float y, float w, float h) {
        Color old = batch.getColor().cpy();
        batch.setColor(BG);
        batch.draw(white, x, y, w, h);
        batch.setColor(GRID);
        for (int i = 1; i < 4; i++) batch.draw(white, x, y + h * i / 4f, w, 1);

        int n = Math.max(2, Math.max(capacity, Math.max(a.size(), b.size())));
        int max = axisMax(a, b);
        line(batch, white, a, n, max, x, y, w, h, BASELINE);
        line(batch, white, b, n, max, x, y, w, h, LRU);
        batch.setColor(old);
    }

    private static void line(SpriteBatch batch, Texture white, QueueHistory hist, int n, int max,
                             float x, float y, float w, float h, Color c) {
        batch.setColor(c);
        int prevPx = -1, prevPy = 0;
        for (int i = 0; i < hist.size(); i++) {
            int px = (int) (x + (w - 1) * i / (float) (n - 1));
            int py = (int) (y + (h - 1) * hist.totalAt(i) / (float) max);
            if (prevPx >= 0 && px == prevPx) {           // 같은 x에 여러 점 → 세로로 이어 그림
                batch.draw(white, px, Math.min(py, prevPy), 1, Math.abs(py - prevPy) + 1);
            } else {
                if (prevPx >= 0) {                        // 이전 점과 높이 차이를 세로 막대로 연결
                    batch.draw(white, prevPx + 1, Math.min(py, prevPy), 1, Math.abs(py - prevPy) + 1);
                    if (px - prevPx > 1) batch.draw(white, prevPx + 1, py, px - prevPx - 1, 1);
                }
                batch.draw(white, px, py, 1, 1);
            }
            prevPx = px;
            prevPy = py;
        }
    }
}
