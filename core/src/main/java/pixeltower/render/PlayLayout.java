package pixeltower.render;

/**
 * 플레이 화면 좌표 (내부 320×180, 왼쪽 아래 원점). libGDX에 의존하지 않는 상수·판정 함수만 둔다.
 * 위쪽 108px = 관제탑 유리창(배경 + 창틀), 아래쪽 72px = 콘솔.
 */
public final class PlayLayout {
    private PlayLayout() {}

    /** 유리창(배경·창틀) 아래쪽 y. 배경은 320×108 */
    public static final float WINDOW_Y = 72, WINDOW_H = 108;
    /** 창틀 좌우 테두리 안쪽 x 범위 (테두리 0..4, 315..319). 세로 기둥(106..110, 212..216)은 허용 */
    public static final float GLASS_X0 = 5, GLASS_X1 = 315;

    /**
     * 활주로 중심선 y (R1 = 가장 먼 활주로 = 위). tools/gen.py의 runways() 공식으로 계산한 값:
     * t = (i+0.5)/n, 띠 높이 h = max(2, round(2 + t(12−0.7n))), 중심 행 = 50 + round(t^1.15 · 54), y = 179 − 점선 행.
     */
    private static final float[][] RUNWAY_YS = {
            null, null, null,
            {122, 105, 85},
            {124, 112, 98, 83},
            {125, 115, 105, 93, 81},
            {126, 118, 109, 100, 90, 80},
            null,
            {127, 121, 115, 108, 101, 94, 86, 79},
    };
    private static final float MIN_TOLERANCE = 4;

    public static float[] runwayYs(int count) {
        if (count < 0 || count >= RUNWAY_YS.length || RUNWAY_YS[count] == null)
            throw new IllegalArgumentException("활주로 " + count + "개 배경 없음");
        return RUNWAY_YS[count].clone();
    }

    /** (x, y)가 어느 활주로 위인지: 유리창 안에서 가장 가까운 중심선 (이웃과의 간격 절반 또는 4px 안), 아니면 −1 */
    public static int runwayAt(float x, float y, int count) {
        if (x < GLASS_X0 || x >= GLASS_X1 || y < WINDOW_Y) return -1;
        float[] ys = RUNWAY_YS[count];
        int best = -1;
        for (int i = 0; i < ys.length; i++)
            if (best < 0 || Math.abs(y - ys[i]) < Math.abs(y - ys[best])) best = i;
        float gap = Float.MAX_VALUE;
        if (best > 0) gap = Math.min(gap, ys[best - 1] - ys[best]);
        if (best + 1 < ys.length) gap = Math.min(gap, ys[best] - ys[best + 1]);
        float tol = Math.max(MIN_TOLERANCE, gap / 2);
        return Math.abs(y - ys[best]) <= tol ? best : -1;
    }

    // ───── 스트립 보드 (콘솔 왼쪽): 2열 × 4행, 왼쪽 = 착륙, 오른쪽 = 이륙 ─────
    public static final float STRIP_W = 92, STRIP_H = 14;
    public static final int STRIP_ROWS = 4;
    private static final float[] COL_X = {6, 102};
    private static final float FIRST_ROW_Y = 52, ROW_STEP = 15;

    /** col열 row행 칸 {x, y, w, h} (row 0 = 위) */
    public static float[] stripRect(int col, int row) {
        return new float[]{COL_X[col], FIRST_ROW_Y - row * ROW_STEP, STRIP_W, STRIP_H};
    }

    /** (x, y) 아래의 칸 {col, row}, 없으면 null */
    public static int[] stripAt(float x, float y) {
        for (int col = 0; col < 2; col++)
            for (int row = 0; row < STRIP_ROWS; row++) {
                float[] r = stripRect(col, row);
                if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]) return new int[]{col, row};
            }
        return null;
    }

    // ───── 하늘 줄 긴급 카드 (유리창 위쪽) ─────
    public static final float SKY_Y = 150, SKY_STEP = 102;

    /** 한 줄에 3장, 4장째부터 아래 줄 (대기 큐 확장으로 최대 6장) */
    public static float[] skyCardRect(int i) { return new float[]{8 + (i % 3) * SKY_STEP, SKY_Y - (i / 3) * (STRIP_H + 2), STRIP_W, STRIP_H}; }

    /** (x, y) 아래의 하늘 카드 번호 (n장 표시 중), 없으면 −1 */
    public static int skyCardAt(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            float[] r = skyCardRect(i);
            if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]) return i;
        }
        return -1;
    }

    /** 콘솔 오른쪽 패널의 표시 창 (시계·코인) */
    public static final float DISPLAY_X = 212, DISPLAY_Y = 48, DISPLAY_W = 98, DISPLAY_H = 14;
    /** 콘솔 오른쪽 패널 글자 영역 왼쪽 */
    public static final float PANEL_X = 210;
}
