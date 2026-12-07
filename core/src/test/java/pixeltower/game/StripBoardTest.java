package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.*;
import pixeltower.policy.BaselinePolicy;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class StripBoardTest {
    PlayerEmergencyHandler handler = new PlayerEmergencyHandler(8);

    /** 자동 관제가 아무것도 처리하지 않는 공항 (지연 1000틱) */
    AirPort airport(Map<Integer, int[]> fuels, Map<Integer, Integer> takeoffs) {
        AirPort[] ap = new AirPort[1];
        AirPort.Arrivals a = new AirPort.Arrivals() {
            public int[] landingFuels(int t) { return fuels.getOrDefault(t, new int[0]); }
            public int takeoffCount(int t)   { return takeoffs.getOrDefault(t, 0); }
        };
        ap[0] = new AirPort(a, new AutoController(new BaselinePolicy(), () -> ap[0].getNow(), () -> 1000, r -> false, p -> false),
                AirportConfig.assignment(), handler);
        return ap[0];
    }

    @Test
    void landingSortedByFuel() {
        AirPort ap = airport(Map.of(1, new int[]{30, 20, 40, 25}), Map.of());
        ap.step();
        StripBoard b = StripBoard.of(ap, handler, ap.getNow(), Loadout.base(), 8);
        List<Integer> limits = b.landing().stream().map(s -> s.plane().limitTime()).toList();
        assertEquals(List.of(20, 25, 30), limits);
        assertTrue(b.landing().stream().allMatch(Strip::landing));
    }

    @Test
    void takeoffSortedByWait() {
        AirPort ap = airport(Map.of(), Map.of(1, 1, 3, 2));
        ap.step(); ap.step(); ap.step();
        StripBoard b = StripBoard.of(ap, handler, ap.getNow(), Loadout.base(), 8);
        assertEquals(3, b.takeoff().size());
        assertEquals(2, b.takeoff().get(0).waited());
        assertEquals(0, b.takeoff().get(1).waited());
        assertTrue(b.takeoff().get(1).plane().id() < b.takeoff().get(2).plane().id());
    }

    @Test
    void limitedPerColumnWithMore() {
        AirPort ap = airport(Map.of(1, new int[]{30, 31, 32, 33, 34}), Map.of());
        ap.step();
        StripBoard b = StripBoard.of(ap, handler, ap.getNow(), Loadout.base(), 8);
        assertEquals(3, b.landing().size());
        assertEquals(2, b.moreLanding());
        assertEquals(0, b.moreTakeoff());
        Loadout l = Loadout.base();
        l.stripsPerColumn = 4;
        assertEquals(4, StripBoard.of(ap, handler, ap.getNow(), l, 8).landing().size());
    }

    @Test
    void warnFlag() {
        AirPort ap = airport(Map.of(1, new int[]{11, 30}), Map.of());
        ap.step();
        StripBoard b = StripBoard.of(ap, handler, ap.getNow(), Loadout.base(), 8);
        assertTrue(b.landing().get(0).warn());
        assertFalse(b.landing().get(1).warn());
        assertEquals(-1, b.landing().get(0).reservedRunway());
    }
}
