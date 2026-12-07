package pixeltower.render;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 위에서 본 공항 배치: 활주로가 크게(12px) 보이고, 12개여도 겹치지 않으며 월드가 화면보다 크면 패닝 */
class WorldLayoutTest {

    @Test
    void runwaysStackWithoutOverlapEvenAtTwelve() {
        WorldLayout l = new WorldLayout(12);
        for (int i = 0; i < 12; i++) {
            float[] r = l.runwayRect(i);
            assertEquals(WorldLayout.RUNWAY_H, r[3]);
            if (i > 0) assertTrue(r[1] >= l.runwayRect(i - 1)[1] + WorldLayout.RUNWAY_H + 4, "R" + (i + 1));
            assertTrue(r[1] + r[3] < l.height(), "월드 안");
        }
        assertTrue(l.height() > 180, "12개면 위아래 패닝");
    }

    @Test
    void smallAirportStillPansSideways() {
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
}
