package pixeltower.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayLayoutTest {

    @Test
    void runwayAtHitsEachCenterline() {
        for (int i = 0; i < PlayLayout.RUNWAY_Y.length; i++) {
            assertEquals(i, PlayLayout.runwayAt(160, PlayLayout.RUNWAY_Y[i]));
            assertEquals(i, PlayLayout.runwayAt(108, PlayLayout.RUNWAY_Y[i]), "기둥 뒤로도 활주로가 이어진다");
        }
    }

    @Test
    void runwayAtRejectsFrameConsoleAndOutside() {
        float r1 = PlayLayout.RUNWAY_Y[0];
        assertEquals(-1, PlayLayout.runwayAt(160, 40));
        assertEquals(-1, PlayLayout.runwayAt(160, 179));
        assertEquals(-1, PlayLayout.runwayAt(1, r1));
        assertEquals(-1, PlayLayout.runwayAt(318, r1));
        assertEquals(-1, PlayLayout.runwayAt(-5, r1));
        assertEquals(-1, PlayLayout.runwayAt(400, r1));
        for (int i = 0; i + 1 < PlayLayout.RUNWAY_Y.length; i++) {
            float mid = (PlayLayout.RUNWAY_Y[i] + PlayLayout.RUNWAY_Y[i + 1]) / 2f;
            if (Math.abs(mid - PlayLayout.RUNWAY_Y[i]) > PlayLayout.RUNWAY_HALF)
                assertEquals(-1, PlayLayout.runwayAt(160, mid));
        }
    }

    @Test
    void cardSlotsDoNotOverlapAndStayInBoard() {
        for (int a = 0; a < PlayLayout.CARD_SLOTS; a++) {
            float[] r = PlayLayout.cardRect(a);
            assertTrue(r[0] >= 0 && r[1] >= 0 && r[1] + r[3] <= PlayLayout.WINDOW_Y, "slot " + a);
            assertEquals(PlayLayout.CARD_W, r[2]);
            assertEquals(PlayLayout.CARD_H, r[3]);
            for (int b = a + 1; b < PlayLayout.CARD_SLOTS; b++) {
                float[] s = PlayLayout.cardRect(b);
                boolean overlap = r[0] < s[0] + s[2] && s[0] < r[0] + r[2] && r[1] < s[1] + s[3] && s[1] < r[1] + r[3];
                assertFalse(overlap, a + " vs " + b);
            }
        }
    }

    @Test
    void cardAtRoundTrips() {
        for (int a = 0; a < PlayLayout.CARD_SLOTS; a++) {
            float[] r = PlayLayout.cardRect(a);
            float cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2;
            assertEquals(a, PlayLayout.cardAt(cx, cy, PlayLayout.CARD_SLOTS));
            assertEquals(a < 3 ? a : -1, PlayLayout.cardAt(cx, cy, 3));
        }
        assertEquals(-1, PlayLayout.cardAt(160, 150, 6));
        assertEquals(3, PlayLayout.cardAt(PlayLayout.cardRect(3)[0] + 1, PlayLayout.cardRect(3)[1] + 1, 10));
    }
}
