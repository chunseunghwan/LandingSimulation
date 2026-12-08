package pixeltower.render;

import pixeltower.tower.Plane;

/**
 * 위에서 본 공항 배치 (월드 좌표, y는 위로). libGDX 비의존 → JUnit으로 검사.
 * 아래 = 계류장(터미널 + 이륙 대기 게이트), 가운데 = 가로 활주로 더미(R1이 아래), 오른쪽 = 홀딩 공역.
 * 월드는 화면(320×180)보다 커서 카메라로 움직인다.
 */
public final class WorldLayout {
    public static final float VIEW_W = 320, VIEW_H = 180;
    public static final float APRON_H = 58, RUNWAY_X = 36, RUNWAY_LEN = 200, RUNWAY_H = 12, RUNWAY_PITCH = 22;
    public static final float HOLD_X = 258, HOLD_DX = 27, HOLD_DY = 26, WIDTH = 340;
    public static final float GATE_X = 162, GATE_DX = 16, TAXI_X = 150;
    private static final float[] GATE_YS = {44, 27, 10};
    private static final int HOLD_COLS = 3, GATE_COLS = 7;

    private final int runways;
    private final float height;

    public WorldLayout(int runways) {
        this.runways = runways;
        this.height = Math.max(VIEW_H, APRON_H + 14 + runways * RUNWAY_PITCH + 34);
    }

    public int runways()   { return runways; }
    public float width()   { return WIDTH; }
    public float height()  { return height; }

    /** 활주로 i 사각형 {x, y, w, h} */
    public float[] runwayRect(int i) {
        return new float[]{RUNWAY_X, APRON_H + 14 + i * RUNWAY_PITCH, RUNWAY_LEN, RUNWAY_H};
    }

    public float runwayCenterY(int i) { return runwayRect(i)[1] + RUNWAY_H / 2; }

    /** 월드 좌표의 활주로 (위아래 4px 여유), 없으면 −1 */
    public int runwayAt(float x, float y) {
        for (int i = 0; i < runways; i++) {
            float[] r = runwayRect(i);
            if (x >= r[0] - 6 && x <= r[0] + r[2] + 6 && y >= r[1] - 4 && y <= r[1] + r[3] + 4) return i;
        }
        return -1;
    }

    /** 홀딩 슬롯 중심 {x, y}: 오른쪽 공역을 위에서부터 3열로 채우고, 넘치면 같은 칸에 조금 비켜서 겹친다 */
    public float[] holding(int slot) {
        int rows = Math.max(1, (int) ((height - 34 - 16) / HOLD_DY) + 1);
        int cap = rows * HOLD_COLS;
        int k = slot % cap, lap = slot / cap;
        float x = HOLD_X + (k % HOLD_COLS) * HOLD_DX + lap * 6;
        float y = height - 34 - (k / HOLD_COLS) * HOLD_DY - lap * 6;
        return new float[]{x, y};
    }

    /** 게이트 {x, y}: 계류장 오른쪽에 3줄 × 7 */
    public float[] gate(int g) {
        int cap = GATE_COLS * GATE_YS.length;
        int k = g % cap, lap = g / cap;
        return new float[]{GATE_X + (k % GATE_COLS) * GATE_DX + lap * 5, GATE_YS[k / GATE_COLS] + lap * 3};
    }

    /** 카메라 왼쪽 아래를 월드 안으로 */
    public float[] clampCamera(float x, float y) { return clampCamera(x, y, 1); }

    /** 확대·축소 zoom에서 보이는 크기 = VIEW × zoom. 공항보다 넓게 보면 가운데에 둔다 */
    public float[] clampCamera(float x, float y, float zoom) {
        return new float[]{clamp(x, WIDTH, VIEW_W * zoom), clamp(y, height, VIEW_H * zoom)};
    }

    private static float clamp(float v, float world, float view) {
        if (view >= world) return (world - view) / 2;
        return Math.max(0, Math.min(world - view, v));
    }

    /** 비행기 그리기 자세: {x, y, 방향(도, 0 = 오른쪽), 고도 0..1 (그림자 거리)} */
    public float[] pose(Plane p, float time) {
        float[] slot = p.isLanding() ? holding(Math.max(0, p.slot())) : gate(Math.max(0, p.slot()));
        float t = (float) p.progress();
        switch (p.state()) {
            case INBOUND -> {
                float sx = WIDTH + 30, sy = slot[1] + 40;
                float x = sx + (slot[0] - sx) * t, y = sy + (slot[1] - sy) * t;
                return new float[]{x, y, deg(slot[0] - sx, slot[1] - sy), 1};
            }
            case HOLDING -> {
                float a = time * 1.3f + p.id() * 1.7f;
                float x = slot[0] + 9 * (float) Math.cos(a), y = slot[1] + 9 * (float) Math.sin(a);
                return new float[]{x, y, (float) Math.toDegrees(a) + 90, 1};
            }
            case PARKED -> { return new float[]{slot[0], slot[1], 90, 0}; }
            case USING -> { return p.isLanding() ? landing(p, slot, t) : takeoff(p, slot, t); }
            default -> { return new float[]{slot[0], slot[1], 0, 0}; }
        }
    }

    private float[] landing(Plane p, float[] slot, float t) {
        float ry = runwayCenterY(Math.max(0, p.runway()));
        float tx = RUNWAY_X + RUNWAY_LEN, endX = RUNWAY_X + 24;
        if (t < 0.3f) {                                     // 활주로 오른쪽 끝으로 접근 (하강)
            float k = t / 0.3f;
            float x = slot[0] + (tx + 20 - slot[0]) * k, y = slot[1] + (ry - slot[1]) * k;
            return new float[]{x, y, deg(tx + 20 - slot[0], ry - slot[1]), 1 - k * 0.8f};
        }
        float k = (t - 0.3f) / 0.7f, ease = 1 - (1 - k) * (1 - k);     // 감속
        float x = tx + 20 - (tx + 20 - endX) * ease;
        return new float[]{x, ry, 180, Math.max(0, 0.2f - k)};
    }

    private float[] takeoff(Plane p, float[] slot, float t) {
        float ry = runwayCenterY(Math.max(0, p.runway()));
        float sx = RUNWAY_X + 10;
        if (t < 0.3f) {                                     // 게이트 → 활주로 왼쪽 끝 (지상 이동)
            float k = t / 0.3f;
            float x = slot[0] + (sx - slot[0]) * k, y = slot[1] + (ry - slot[1]) * k;
            return new float[]{x, y, deg(sx - slot[0], ry - slot[1]), 0};
        }
        float k = (t - 0.3f) / 0.7f;                        // 가속하며 오른쪽으로, 끝에서 이륙
        float x = sx + (RUNWAY_LEN + 60) * k * k;
        return new float[]{x, ry, 0, Math.max(0, (k - 0.55f) / 0.45f)};
    }

    private static float deg(float dx, float dy) { return (float) Math.toDegrees(Math.atan2(dy, dx)); }
}
