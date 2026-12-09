package pixeltower.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PixelViewportTest {

    @Test void scaleAt1280x720is4() { assertEquals(4, PixelViewport.scaleFor(1280, 720)); }
    @Test void scaleAt1366x768is4() { assertEquals(4, PixelViewport.scaleFor(1366, 768)); }
    @Test void scaleAt300x200is1()  { assertEquals(1, PixelViewport.scaleFor(300, 200)); }

    @Test
    void toInternalCenter() {
        float[] p = PixelViewport.toInternal(640, 360, 1280, 720);
        assertEquals(160f, p[0], 1e-6);
        assertEquals(90f, p[1], 1e-6);
    }

    @Test
    void toInternalWithLetterbox() {
        // 1400×720: 배율 4, 좌우 레터박스 60px
        float[] p = PixelViewport.toInternal(60, 719, 1400, 720);
        assertEquals(0, (int) Math.floor(p[0]));
        assertEquals(0, (int) Math.floor(p[1]));
        assertTrue(PixelViewport.toInternal(59, 0, 1400, 720)[0] < 0);
    }

    @Test
    void buttonHitAtOddWindow() {
        // 1000×600: 배율 3, 오프셋 (20, 30). 버튼: 내부 x 106..214, 위에서 70..86 → 내부 y 94..110
        int w = 1000, h = 600, s = PixelViewport.scaleFor(w, h);
        assertEquals(3, s);
        assertEquals(20, PixelViewport.offsetX(w, h));
        assertEquals(30, PixelViewport.offsetY(w, h));
        float cx = 160, cy = 102;                                  // 버튼 중앙 (내부 좌표)
        int sx = (int) (PixelViewport.offsetX(w, h) + cx * s);
        int sy = (int) (PixelViewport.offsetY(w, h) + (PixelViewport.HEIGHT - cy) * s);
        float[] p = PixelViewport.toInternal(sx, sy, w, h);
        assertTrue(p[0] >= 106 && p[0] < 214 && p[1] >= 94 && p[1] < 110, p[0] + "," + p[1]);
    }

    @Test
    void tinyWindowStillScale1() {
        assertEquals(1, PixelViewport.scaleFor(100, 50));
        // 창이 320×180보다 작으면 오프셋이 음수 (가운데 기준으로 잘림)
        assertTrue(PixelViewport.offsetX(100, 50) < 0);
    }
}
