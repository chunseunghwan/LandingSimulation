package pixeltower.render;

/**
 * 내부 해상도 320×180을 창에 정수 배율로 확대할 때의 계산 (libGDX 비의존 → JUnit으로 검사).
 * 화면 좌표는 위→아래(y가 아래로 증가), 내부 좌표는 libGDX 관례대로 아래→위.
 */
public final class PixelViewport {
    public static final int WIDTH = 320, HEIGHT = 180;

    private PixelViewport() {}

    /** 창에 들어가는 가장 큰 정수 배율 (최소 1) */
    public static int scaleFor(int screenW, int screenH) {
        return Math.max(1, Math.min(screenW / WIDTH, screenH / HEIGHT));
    }

    /** 레터박스 왼쪽 여백 (창이 320보다 작으면 음수 = 양쪽이 잘림) */
    public static int offsetX(int screenW, int screenH) {
        return (screenW - WIDTH * scaleFor(screenW, screenH)) / 2;
    }

    /** 레터박스 위·아래 여백 */
    public static int offsetY(int screenW, int screenH) {
        return (screenH - HEIGHT * scaleFor(screenW, screenH)) / 2;
    }

    /** 화면 좌표(마우스) → 내부 좌표. 결과가 0..320, 0..180 밖이면 레터박스 위 */
    public static float[] toInternal(int screenX, int screenY, int screenW, int screenH) {
        int s = scaleFor(screenW, screenH);
        float x = (screenX - offsetX(screenW, screenH)) / (float) s;
        float y = HEIGHT - (screenY - offsetY(screenW, screenH)) / (float) s;
        return new float[]{x, y};
    }
}
