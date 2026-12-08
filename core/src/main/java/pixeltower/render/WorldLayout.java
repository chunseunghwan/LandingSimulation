package pixeltower.render;

import pixeltower.tower.Plane;

/**
 * 위에서 본 공항 배치 (월드 좌표, y는 위로). libGDX 비의존 → JUnit으로 검사.
 * 아래 = 계류장(터미널 + 이륙 대기 게이트), 가운데 = 가로 활주로 더미(R1이 아래, 많으면 두 열), 오른쪽 = 홀딩 공역.
 * 기본 화면은 fitView(): 활주로 수와 관계없이 공항 전체가 한눈에 보인다.
 */
public final class WorldLayout {
    public static final float VIEW_W = 320, VIEW_H = 180;
    public static final float APRON_H = 58, RUNWAY_X = 50, RUNWAY_LEN = 200, RUNWAY_H = 12, RUNWAY_PITCH = 22;
    public static final float HOLD_DX = 27, HOLD_DY = 26;
    /** 활주로 오른쪽 끝 → 홀딩 공역 시작, 홀딩 공역 폭, 열 사이 간격 (이륙 활주 + 이름표 자리) */
    public static final float HOLD_GAP = 22, HOLD_W = 82, COL_GAP = 90;
    public static final float GATE_X = 162, GATE_DX = 16, TAXI_DX = 114;
    private static final float[] GATE_YS = {44, 27, 10};
    private static final int HOLD_COLS = 3, GATE_COLS = 7;

    private final int runways, columns, perColumn;
    private final float width, height, holdX;

    /** 활주로가 많으면 두 열로 펼친다: 공항 전체 화면이 더 크게(덜 축소해서) 보이는 쪽을 고른다 */
    public WorldLayout(int runways) {
        this.runways = runways;
        int best = 1;
        if (fitZoom(2, runways) < fitZoom(1, runways) - 1e-4f) best = 2;
        this.columns = best;
        this.perColumn = rows(best, runways);
        this.width = widthFor(best);
        this.height = heightFor(perColumn);
        this.holdX = width - HOLD_W;
    }

    private static int rows(int cols, int n)    { return Math.max(1, (n + cols - 1) / cols); }
    private static float widthFor(int cols)     { return RUNWAY_X + cols * RUNWAY_LEN + (cols - 1) * COL_GAP + HOLD_GAP + HOLD_W; }
    private static float heightFor(int rows)    { return Math.max(VIEW_H, APRON_H + 14 + rows * RUNWAY_PITCH + 34); }
    private static float fitZoom(int cols, int n) {
        return Math.max(widthFor(cols) / VIEW_W, heightFor(rows(cols, n)) / (VIEW_TOP - VIEW_BOTTOM));
    }

    public int runways()   { return runways; }
    public int columns()   { return columns; }
    public float width()   { return width; }
    public float height()  { return height; }
    /** 계류장(회색) 폭: 홀딩 공역 바로 앞까지 */
    public float apronWidth() { return holdX + 4; }

    /** 열 c의 활주로 왼쪽 끝 x */
    public float columnX(int c) { return RUNWAY_X + c * (RUNWAY_LEN + COL_GAP); }
    /** 열 c의 유도로 x */
    public float taxiX(int c)   { return columnX(c) + TAXI_DX; }
    /** 열 c의 맨 위 활주로 번호 */
    public int topOfColumn(int c) { return Math.min(runways, (c + 1) * perColumn) - 1; }

    /** 활주로 i 사각형 {x, y, w, h}: 왼쪽 열 아래부터 R1, R2 …, 넘치면 오른쪽 열 */
    public float[] runwayRect(int i) {
        int c = i / perColumn, row = i % perColumn;
        return new float[]{columnX(c), APRON_H + 14 + row * RUNWAY_PITCH, RUNWAY_LEN, RUNWAY_H};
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
        float x = holdX + (k % HOLD_COLS) * HOLD_DX + lap * 6;
        float y = height - 34 - (k / HOLD_COLS) * HOLD_DY - lap * 6;
        return new float[]{x, y};
    }

    /** 게이트 {x, y}: 계류장 오른쪽에 3줄 × 7 */
    public float[] gate(int g) {
        int cap = GATE_COLS * GATE_YS.length;
        int k = g % cap, lap = g / cap;
        return new float[]{GATE_X + (k % GATE_COLS) * GATE_DX + lap * 5, GATE_YS[k / GATE_COLS] + lap * 3};
    }

    /** HUD 막대를 뺀 화면 영역 (아래 막대 16, 위 막대 14) */
    public static final float VIEW_BOTTOM = 16, VIEW_TOP = 166;

    /** 공항 전체가 HUD 막대 사이에 한눈에 들어오는 {zoom, camX, camY}. 활주로가 늘수록 더 멀리서 본다 */
    public float[] fitView() {
        float availH = VIEW_TOP - VIEW_BOTTOM;
        float zoom = Math.max(width / VIEW_W, height / availH);
        float camX = (width - VIEW_W * zoom) / 2;
        float camY = -zoom * (VIEW_BOTTOM + (availH - height / zoom) / 2);
        return new float[]{zoom, camX, camY};
    }

    /** 카메라 왼쪽 아래를 월드 안으로 */
    public float[] clampCamera(float x, float y) { return clampCamera(x, y, 1); }

    /** 확대·축소 zoom에서 보이는 크기 = VIEW × zoom. 공항보다 넓게 보면 가운데에 둔다 */
    public float[] clampCamera(float x, float y, float zoom) {
        return new float[]{clamp(x, width, VIEW_W * zoom), clamp(y, height, VIEW_H * zoom)};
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
                float sx = width + 30, sy = slot[1] + 40;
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
        float rx = runwayRect(Math.max(0, p.runway()))[0];
        float tx = rx + RUNWAY_LEN, endX = rx + 24;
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
        float sx = runwayRect(Math.max(0, p.runway()))[0] + 10;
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
