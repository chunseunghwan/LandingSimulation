package pixeltower.render;

/**
 * 플레이 화면 좌표 (내부 320×180, 왼쪽 아래 원점). libGDX에 의존하지 않는 상수·판정 함수만 둔다.
 * 위쪽 108px = 관제탑 유리창(배경 + 창틀), 아래쪽 72px = 콘솔.
 * 값은 backgrounds/tier1_low_day.png, ui/window_frame.png, ui/console_panel.png에서 직접 잰 것.
 */
public final class PlayLayout {
    private PlayLayout() {}

    /** 유리창(배경·창틀) 아래쪽 y. 배경은 320×108 */
    public static final float WINDOW_Y = 72, WINDOW_H = 108;

    /** 활주로 R1·R2·R3 점선 중심선의 내부 y (배경 이미지의 흰 점선 행: 위에서 57, 74, 94번째 줄) */
    public static final float[] RUNWAY_Y = {122, 105, 85};
    /** 중심선 위아래로 이 범위 안이면 그 활주로에 놓은 것으로 본다 */
    public static final float RUNWAY_HALF = 6;
    /** 창틀 좌우 테두리 안쪽 x 범위 (테두리 0..4, 315..319). 세로 기둥(106..110, 212..216)은 허용 */
    public static final float GLASS_X0 = 5, GLASS_X1 = 315;
    /** 세로 기둥 x 범위 (그리기 참고용) */
    public static final float[][] FRAME_X = {{0, 5}, {106, 111}, {212, 217}, {315, 320}};

    /** 긴급 카드: 콘솔 왼쪽 보드(줄 간격 15px)에 2열×3행. 높이는 스트립 원본 14px 그대로 */
    public static final float CARD_W = 92, CARD_H = 14;
    public static final int CARD_SLOTS = 6;
    private static final float BOARD_X = 6, COL_GAP = 4, FIRST_ROW_Y = 52, ROW_STEP = 15;

    /** 콘솔 오른쪽 패널의 표시 창 (시계) */
    public static final float DISPLAY_X = 212, DISPLAY_Y = 48, DISPLAY_W = 98, DISPLAY_H = 14;
    /** 콘솔 오른쪽 패널 글자 영역 왼쪽 */
    public static final float PANEL_X = 210;

    /** (x, y)가 어느 활주로 위인지: 인덱스, 아니면 −1 */
    public static int runwayAt(float x, float y) {
        if (x < GLASS_X0 || x >= GLASS_X1) return -1;
        for (int i = 0; i < RUNWAY_Y.length; i++)
            if (Math.abs(y - RUNWAY_Y[i]) <= RUNWAY_HALF) return i;
        return -1;
    }

    /** slot번째 카드 칸 {x, y, w, h} (slot 0 = 왼쪽 위, 왼→오, 위→아래) */
    public static float[] cardRect(int slot) {
        int col = slot % 2, row = slot / 2;
        return new float[]{BOARD_X + col * (CARD_W + COL_GAP), FIRST_ROW_Y - row * ROW_STEP, CARD_W, CARD_H};
    }

    /** (x, y) 아래의 카드 칸, 없거나 cardCount 이상이면 −1 */
    public static int cardAt(float x, float y, int cardCount) {
        int n = Math.min(cardCount, CARD_SLOTS);
        for (int s = 0; s < n; s++) {
            float[] r = cardRect(s);
            if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]) return s;
        }
        return -1;
    }
}
