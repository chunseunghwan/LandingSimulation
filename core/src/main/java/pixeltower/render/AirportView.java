package pixeltower.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pixeltower.model.AirPlane;
import pixeltower.model.AirPort;
import pixeltower.model.Runway;

import java.util.ArrayDeque;
import java.util.List;

/**
 * 공항 하나를 위에서 내려다본 모습으로 그린다 (내부 좌표 160×~100 영역).
 * 활주로마다 한 줄: 왼쪽 = 착륙 큐(큐마다 한 줄), 가운데 = 활주로 띠, 오른쪽 = 이륙 큐.
 * 큐의 비행기는 작은 표식(최대 6개 + "+n"), 이번 시간에 처리된 비행기는 활주로 위를 지나가는 애니메이션.
 */
public class AirportView {
    public static final int MAX_MARKS = 6;

    /** 글자 그리기 (화면이 작은 글꼴로 그려 준다). (x, yTop) = 내부 좌표 */
    public interface Labeler { void label(String text, float x, float yTop); }
    static final float ANIM = 0.4f;   // 활주로 통과 애니메이션 길이 (초)

    private static final Color GROUND = new Color(0.12f, 0.2f, 0.14f, 1f);
    private static final Color STRIP = new Color(0.32f, 0.33f, 0.36f, 1f);
    private static final Color STRIP_EDGE = new Color(0.2f, 0.2f, 0.23f, 1f);
    private static final Color CENTER_LINE = new Color(0.9f, 0.9f, 0.85f, 1f);
    private static final Color LANDING = new Color(0.45f, 0.8f, 1f, 1f);
    private static final Color URGENT = new Color(1f, 0.6f, 0.2f, 1f);
    private static final Color TAKEOFF = new Color(1f, 0.9f, 0.4f, 1f);
    private static final Color QUEUE_BG = new Color(0.06f, 0.1f, 0.08f, 1f);

    /** 화면에 표시할 사건 하나 (로그 한 줄을 해석한 것) */
    record Event(int runwayIndex, Kind kind) {}
    enum Kind { LAND, TAKEOFF, EMERGENCY, CRASH }

    /** 로그 한 줄 → 사건. "R1: 착륙 #2", "R3: 긴급착륙 #8", "R2: 이륙 #3", "사고! #12 ..." */
    static Event parse(String line) {
        if (line.startsWith("사고")) return new Event(-1, Kind.CRASH);
        if (!line.startsWith("R")) return null;
        int colon = line.indexOf(':');
        if (colon < 2) return null;
        int idx;
        try { idx = Integer.parseInt(line.substring(1, colon)) - 1; } catch (NumberFormatException e) { return null; }
        if (line.contains("긴급착륙")) return new Event(idx, Kind.EMERGENCY);
        if (line.contains("착륙")) return new Event(idx, Kind.LAND);
        if (line.contains("이륙")) return new Event(idx, Kind.TAKEOFF);
        return null;
    }

    /**
     * @param t     애니메이션 진행 (0 = 방금 단위 시간이 지남, 1 이상 = 끝남)
     * @param log   이번 단위 시간의 사건 로그
     */
    public void draw(SpriteBatch batch, Art art, AirPort ap, List<String> log, float t,
                     float x, float y, float w, float h, Labeler labels) {
        Texture white = art.white();
        Color old = batch.getColor().cpy();
        batch.setColor(GROUND);
        batch.draw(white, x, y, w, h);

        List<Runway> runways = ap.runways();
        float rowH = h / runways.size();
        float qW = 44, stripX = x + qW + 4, stripW = w - 2 * qW - 8;
        float[] stripY = new float[runways.size()];

        for (int i = 0; i < runways.size(); i++) {
            Runway r = runways.get(i);
            float rowTop = y + h - i * rowH;
            float sy = rowTop - rowH / 2f - 3;
            stripY[i] = sy;
            // 활주로 띠 (이륙 전용은 조금 어둡게)
            batch.setColor(STRIP_EDGE);
            batch.draw(white, stripX - 1, sy - 1, stripW + 2, 8);
            batch.setColor(r.canLand() ? STRIP : STRIP_EDGE);
            batch.draw(white, stripX, sy, stripW, 6);
            batch.setColor(CENTER_LINE);
            for (float dx = 10; dx < stripW - 4; dx += 8) batch.draw(white, stripX + dx, sy + 2.5f, 4, 1);
            labels.label("R" + r.number(), stripX + 1, sy + 13);

            // 착륙 큐: 큐마다 한 줄
            List<ArrayDeque<AirPlane>> lq = r.landingQueues();
            float lqH = Math.min(6, (rowH - 2) / Math.max(1, lq.size()));
            for (int q = 0; q < lq.size(); q++) {
                float qy = rowTop - rowH / 2f + (lq.size() * lqH) / 2f - (q + 1) * lqH;
                drawQueue(batch, white, lq.get(q), x + 2, qy, qW - 4, lqH - 1, true, labels);
            }
            if (r.hasTakeoffQueue())
                drawQueue(batch, white, r.takeoffQueue(), stripX + stripW + 4, sy, qW - 4, 5, false, labels);
        }

        // 이번 단위 시간에 처리된 비행기: 활주로 위를 왼쪽 → 오른쪽으로
        boolean crashed = false;
        for (String line : log) {
            Event e = parse(line);
            if (e == null) continue;
            if (e.kind() == Kind.CRASH) { crashed = true; continue; }
            if (e.runwayIndex() < 0 || e.runwayIndex() >= runways.size() || t >= 1) continue;
            float p = switch (e.kind()) {
                case TAKEOFF -> t * t;                       // 점점 빨라짐 (이륙)
                default -> 1 - (1 - t) * (1 - t);            // 점점 느려짐 (착륙)
            };
            Texture plane = art.tex(e.kind() == Kind.EMERGENCY ? "planes/plane_small_emergency.png" : "planes/plane_small.png");
            float px = stripX - plane.getWidth() / 2f + p * stripW;
            float py = stripY[e.runwayIndex()] - 1 + (e.kind() == Kind.TAKEOFF ? p * 6 : (1 - p) * 4);
            batch.setColor(Color.WHITE);
            batch.draw(plane, Math.round(px), Math.round(py));
        }
        if (crashed && t < 1) {
            int frame = Math.min(3, (int) (t * 4));
            Texture ex = art.tex("effects/explosion_" + frame + ".png");
            batch.setColor(Color.WHITE);
            batch.draw(ex, Math.round(x + w / 2f - 12), Math.round(y + h / 2f - 12));
        }
        batch.setColor(old);
    }

    private static void drawQueue(SpriteBatch batch, Texture white, ArrayDeque<AirPlane> q,
                                  float x, float y, float w, float h, boolean landing, Labeler labels) {
        Color old = batch.getColor().cpy();
        batch.setColor(QUEUE_BG);
        batch.draw(white, x, y, w, h);
        int i = 0;
        // 왼쪽 끝이 큐의 앞(먼저 처리될 비행기)이 되도록, 활주로 쪽(착륙=오른쪽, 이륙=왼쪽)부터 채운다
        for (AirPlane p : q) {
            if (i >= MAX_MARKS) break;
            batch.setColor(landing ? (p.limitTime() <= 3 ? URGENT : LANDING) : TAKEOFF);
            float mx = landing ? x + w - 5 - i * 5 : x + 1 + i * 5;
            batch.draw(white, mx, y + 1, 4, Math.max(1, h - 2));
            i++;
        }
        batch.setColor(old);
        if (q.size() > MAX_MARKS)     // 넘친 수: 큐 끝 쪽에 "+n"
            labels.label("+" + (q.size() - MAX_MARKS), landing ? x : x + 1 + MAX_MARKS * 5, y + h + 1);
    }
}
