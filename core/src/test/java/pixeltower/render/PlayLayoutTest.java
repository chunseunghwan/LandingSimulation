package pixeltower.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayLayoutTest {

    @Test
    void runwayYsForEachCount() {
        assertArrayEquals(new float[]{122, 105, 85}, PlayLayout.runwayYs(3));
        assertArrayEquals(new float[]{124, 112, 98, 83}, PlayLayout.runwayYs(4));
        assertArrayEquals(new float[]{127, 121, 115, 108, 101, 94, 86, 79}, PlayLayout.runwayYs(8));
        for (int n : new int[]{3, 4, 5, 6, 8}) assertEquals(n, PlayLayout.runwayYs(n).length);
        assertThrows(IllegalArgumentException.class, () -> PlayLayout.runwayYs(7));
    }

    @Test
    void runwayAtHitsEachCenterline() {
        for (int n : new int[]{3, 4, 5, 6, 8}) {
            float[] ys = PlayLayout.runwayYs(n);
            for (int i = 0; i < n; i++) {
                assertEquals(i, PlayLayout.runwayAt(160, ys[i], n), n + "개 R" + (i + 1));
                assertEquals(i, PlayLayout.runwayAt(108, ys[i], n), "기둥 뒤로도 활주로가 이어진다");
            }
        }
    }

    @Test
    void nearestRunwayWins() {
        assertEquals(0, PlayLayout.runwayAt(160, 114, 3));
        assertEquals(1, PlayLayout.runwayAt(160, 112, 3));
        assertEquals(1, PlayLayout.runwayAt(160, 119.5f, 8));
        assertEquals(2, PlayLayout.runwayAt(160, 116, 8));
    }

    @Test
    void clickOutsideWindowIsNoRunway() {
        assertEquals(-1, PlayLayout.runwayAt(160, 40, 3));    // 콘솔
        assertEquals(-1, PlayLayout.runwayAt(160, 60, 3));
        assertEquals(-1, PlayLayout.runwayAt(160, 179, 3));   // 하늘 위쪽
        assertEquals(-1, PlayLayout.runwayAt(160, 150, 3));
        assertEquals(-1, PlayLayout.runwayAt(1, 122, 3));     // 창틀
        assertEquals(-1, PlayLayout.runwayAt(318, 122, 3));
        assertEquals(-1, PlayLayout.runwayAt(-5, 122, 3));
        assertEquals(-1, PlayLayout.runwayAt(400, 122, 3));
        assertEquals(-1, PlayLayout.runwayAt(160, 70, 3));    // R3 아래 잔디 너머
    }

    @Test
    void stripAtGridAndGaps() {
        assertArrayEquals(new float[]{6, 52, 92, 14}, PlayLayout.stripRect(0, 0));
        assertArrayEquals(new float[]{102, 7, 92, 14}, PlayLayout.stripRect(1, 3));
        for (int col = 0; col < 2; col++)
            for (int row = 0; row < PlayLayout.STRIP_ROWS; row++) {
                float[] r = PlayLayout.stripRect(col, row);
                assertArrayEquals(new int[]{col, row}, PlayLayout.stripAt(r[0] + 1, r[1] + 1));
                assertArrayEquals(new int[]{col, row}, PlayLayout.stripAt(r[0] + r[2] - 1, r[1] + r[3] - 1));
            }
        assertNull(PlayLayout.stripAt(99, 58));     // 열 사이
        assertNull(PlayLayout.stripAt(50, 67));     // 보드 위
        assertNull(PlayLayout.stripAt(250, 30));    // 오른쪽 패널
    }

    @Test
    void skyCardAt() {
        for (int i = 0; i < 3; i++) {
            float[] r = PlayLayout.skyCardRect(i);
            assertArrayEquals(new float[]{8 + i * 102, 150, 92, 14}, r);
            assertEquals(i, PlayLayout.skyCardAt(r[0] + 46, r[1] + 7, 3));
            assertEquals(-1, PlayLayout.skyCardAt(r[0] + 46, r[1] + 7, i));
        }
        assertEquals(-1, PlayLayout.skyCardAt(160, 122, 3));
        assertEquals(-1, PlayLayout.skyCardAt(105, 157, 3));   // 카드 사이
    }

    @Test
    void upToSixSkyCardsStayOnScreenWithoutOverlap() {   // 대기 큐 확장(#13) 최대 3레벨 → 6장
        for (int i = 0; i < 6; i++) {
            float[] r = PlayLayout.skyCardRect(i);
            assertTrue(r[0] >= 0 && r[0] + r[2] <= 320 && r[1] >= PlayLayout.WINDOW_Y && r[1] + r[3] <= 180, "card " + i);
            assertEquals(i, PlayLayout.skyCardAt(r[0] + 46, r[1] + 7, 6));
            for (int j = 0; j < i; j++) {
                float[] q = PlayLayout.skyCardRect(j);
                assertFalse(r[0] < q[0] + q[2] && q[0] < r[0] + r[2] && r[1] < q[1] + q[3] && q[1] < r[1] + r[3], i + " overlaps " + j);
            }
        }
    }
}
