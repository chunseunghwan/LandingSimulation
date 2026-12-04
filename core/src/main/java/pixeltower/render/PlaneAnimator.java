package pixeltower.render;

import pixeltower.model.Movement;

/**
 * 활주로 이동 하나의 애니메이션 경로. t = 0..1 진행률 → 비행기 중심의 내부 좌표 {x, y}.
 * 착륙(긴급 포함): 왼쪽 위에서 내려와 접지 후 감속. 이륙: 가운데서 가속해 오른쪽 위로.
 * 복행: 내려오다가 활주로 바로 위에서 다시 상승.
 */
public final class PlaneAnimator {
    private PlaneAnimator() {}

    private static final float ENTRY_X = -24, EXIT_X = 344, TOUCH_X = 100, STOP_X = 236, ROLL_X = 120, LIFT_X = 230;

    public static float[] position(Movement.Kind kind, int runwayIndex, float t) {
        float ry = PlayLayout.RUNWAY_Y[runwayIndex];
        t = Math.max(0, Math.min(1, t));
        switch (kind) {
            case LAND, EMERGENCY_LAND -> {
                if (t < 0.45f) {                                   // 하강
                    float u = t / 0.45f;
                    return new float[]{lerp(ENTRY_X, TOUCH_X, u), lerp(ry + 30, ry, easeOut(u))};
                }
                float u = (t - 0.45f) / 0.55f;                      // 접지 후 감속
                return new float[]{lerp(TOUCH_X, STOP_X, easeOut(u)), ry};
            }
            case TAKEOFF -> {
                if (t < 0.55f) {                                   // 활주로에서 가속
                    float u = t / 0.55f;
                    return new float[]{lerp(ROLL_X, LIFT_X, u * u), ry};
                }
                float u = (t - 0.55f) / 0.45f;                      // 상승
                return new float[]{lerp(LIFT_X, EXIT_X, u), ry + 40 * u * u};
            }
            default -> {                                           // GO_AROUND
                if (t < 0.5f) {
                    float u = t / 0.5f;
                    return new float[]{lerp(ENTRY_X, TOUCH_X + 20, u), lerp(ry + 30, ry + 5, easeOut(u))};
                }
                float u = (t - 0.5f) / 0.5f;
                return new float[]{lerp(TOUCH_X + 20, EXIT_X, u), ry + 5 + 45 * u * u};
            }
        }
    }

    /** 코인 팝업 위치: 착륙은 접지점 근처, 이륙은 이륙점 근처 */
    public static float[] payoutSpot(Movement.Kind kind, int runwayIndex) {
        float ry = PlayLayout.RUNWAY_Y[runwayIndex];
        return kind == Movement.Kind.TAKEOFF ? new float[]{LIFT_X, ry + 8} : new float[]{TOUCH_X + 40, ry + 8};
    }

    private static float lerp(float a, float b, float u) { return a + (b - a) * u; }
    private static float easeOut(float u)               { return 1 - (1 - u) * (1 - u); }
}
