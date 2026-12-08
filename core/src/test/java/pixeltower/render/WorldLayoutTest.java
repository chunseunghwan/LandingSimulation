package pixeltower.render;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 위에서 본 공항 배치: 활주로가 크게(12px) 보이고, 12개여도 겹치지 않으며 월드가 화면보다 크면 패닝 */
class WorldLayoutTest {

    @Test
    void runwaysNeverOverlapEvenAtTwelve() {
        WorldLayout l = new WorldLayout(12);
        for (int i = 0; i < 12; i++) {
            float[] r = l.runwayRect(i);
            assertEquals(WorldLayout.RUNWAY_H, r[3]);
            assertTrue(r[0] >= 0 && r[0] + r[2] < l.width() && r[1] + r[3] < l.height(), "월드 안 R" + (i + 1));
            for (int j = 0; j < i; j++) {
                float[] o = l.runwayRect(j);
                boolean apart = r[0] >= o[0] + o[2] + 34 || o[0] >= r[0] + r[2] + 34   // 옆 열: 이름표 자리
                        || r[1] >= o[1] + o[3] + 4 || o[1] >= r[1] + r[3] + 4;
                assertTrue(apart, "R" + (i + 1) + " vs R" + (j + 1));
            }
        }
    }

    /** 활주로가 많으면 두 열로 펼쳐서, 한 열로 쌓을 때보다 크게(덜 축소해서) 보인다 */
    @Test
    void manyRunwaysSpreadIntoTwoColumns() {
        assertEquals(1, new WorldLayout(5).columns());
        WorldLayout l = new WorldLayout(12);
        assertEquals(2, l.columns());
        assertTrue(l.fitView()[0] < (WorldLayout.APRON_H + 14 + 12 * WorldLayout.RUNWAY_PITCH + 34) / 150f, "한 열보다 크게 보임");
        assertTrue(l.runwayRect(6)[0] > l.runwayRect(5)[0], "R7부터 오른쪽 열");
        float right = l.runwayRect(11)[0] + l.runwayRect(11)[2];
        for (int i = 0; i < 12; i++) assertTrue(l.holding(i)[0] > right, "홀딩은 모든 활주로 오른쪽");
    }

    @Test
    void smallAirportFillsTheScreen() {
        WorldLayout l = new WorldLayout(2);
        assertEquals(180, l.height());
        assertTrue(l.width() > 320);
    }

    @Test
    void runwayHitTestFindsTheRunway() {
        WorldLayout l = new WorldLayout(5);
        for (int i = 0; i < 5; i++) {
            float[] r = l.runwayRect(i);
            assertEquals(i, l.runwayAt(r[0] + r[2] / 2, r[1] + r[3] / 2));
        }
        assertEquals(-1, l.runwayAt(5, 5));
    }

    @Test
    void slotsAndGatesAreDistinctAndInsideWorld() {
        WorldLayout l = new WorldLayout(3);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 18; i++) {
            float[] h = l.holding(i);
            assertTrue(h[0] > l.runwayRect(0)[0] + l.runwayRect(0)[2], "홀딩은 활주로 오른쪽");
            assertTrue(h[1] > 0 && h[1] < l.height());
            assertTrue(seen.add(Math.round(h[0]) + "," + Math.round(h[1])), "슬롯 " + i);
        }
        seen.clear();
        for (int g = 0; g < 21; g++) {
            float[] p = l.gate(g);
            assertTrue(p[1] < l.runwayRect(0)[1], "게이트는 활주로 아래 계류장");
            assertTrue(seen.add(Math.round(p[0]) + "," + Math.round(p[1])), "게이트 " + g);
        }
    }

    @Test
    void cameraClampsInsideWorld() {
        WorldLayout l = new WorldLayout(12);
        float[] c = l.clampCamera(-50, 9999);
        assertEquals(0, c[0]);
        assertEquals(l.height() - 180, c[1]);
    }

    /** 활주로가 몇 개든 공항 전체가 위·아래 HUD 막대(아래 16, 위 14) 사이에 한눈에 들어온다 */
    @Test
    void fitViewShowsWholeAirportBetweenHudBars() {
        for (int n : new int[]{2, 3, 5, 9, 12, 16}) {
            WorldLayout l = new WorldLayout(n);
            float[] v = l.fitView();
            float zoom = v[0], camX = v[1], camY = v[2];
            float left = (0 - camX) / zoom, right = (l.width() - camX) / zoom;
            float bottom = (0 - camY) / zoom, top = (l.height() - camY) / zoom;
            assertTrue(left >= -0.01f && right <= 320.01f, n + ": 가로 " + left + ".." + right);
            assertTrue(bottom >= 15.99f && top <= 166.01f, n + ": 세로 " + bottom + ".." + top);
            assertTrue(Math.abs((left + right) / 2 - 160) < 0.01f, "가운데");
            assertTrue(right - left > 319.9f || top - bottom > 149.9f, "남는 공간 없이 꽉 차게");
        }
    }
}
