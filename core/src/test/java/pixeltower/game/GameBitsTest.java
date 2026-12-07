package pixeltower.game;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GameBitsTest {
    final GameRules base = GameRules.base();

    @Test
    void clockFormatsFromStartHour() {
        assertEquals("08:00", Shift.clock(base, 0));
        assertEquals("10:30", Shift.clock(base, 150));
        assertEquals("16:00", Shift.clock(base, 480));
    }

    @Test
    void callsignsAreDeterministicAndVaried() {
        assertEquals(Callsigns.of(42), Callsigns.of(42));
        assertTrue(Callsigns.of(42).matches("[A-Z0-9]{2}\\d{3}"), Callsigns.of(42));
        Set<String> seen = new HashSet<>();
        for (int id = 2; id <= 200; id += 2) {
            String c = Callsigns.of(id);
            assertTrue(c.matches("[A-Z0-9]{2}\\d{3}"), c);
            seen.add(c);
        }
        assertTrue(seen.size() >= 20, "서로 다른 콜사인 " + seen.size());
    }

    @Test
    void planeTypeMixIsRoughly50_35_15() {
        Map<PlaneType, Integer> n = new EnumMap<>(PlaneType.class);
        for (int id = 1; id <= 3000; id++) n.merge(PlaneType.of(id), 1, Integer::sum);
        assertBetween(n.getOrDefault(PlaneType.SMALL, 0) / 30.0, 40, 60);
        assertBetween(n.getOrDefault(PlaneType.MEDIUM, 0) / 30.0, 25, 45);
        assertBetween(n.getOrDefault(PlaneType.LARGE, 0) / 30.0, 8, 22);
        assertEquals("planes/plane_small.png", PlaneType.SMALL.sprite());
        assertEquals("planes/plane_large_emergency.png", PlaneType.LARGE.emergencySprite());
    }

    @Test
    void arrivalsAreSeededAndShaped() {
        GameArrivals a = new GameArrivals(base, new Random(5)), b = new GameArrivals(base, new Random(5));
        for (int t = 1; t <= 100; t++) {
            assertArrayEquals(a.landingFuels(t), b.landingFuels(t));
            assertEquals(a.takeoffCount(t), b.takeoffCount(t));
        }
        GameRules longShift = new GameRules(20000, base.tickSeconds(), base.declareAt(), base.landingRate(),
                base.takeoffRate(), base.minLimit(), base.maxLimit(), base.lowFuelChance(), base.lowFuelMin(),
                base.lowFuelMax(), base.emergencyBonus(), base.startHour());
        GameArrivals c = new GameArrivals(longShift, new Random(9));
        long landings = 0;
        for (int t = 1; t <= 10000; t++) {
            int[] f = c.landingFuels(t);
            landings += f.length;
            for (int x : f) assertTrue(x >= base.lowFuelMin() && x <= base.maxLimit(), "연료 " + x);
            c.takeoffCount(t);
        }
        assertEquals(base.landingRate(), landings / 10000.0, 0.05);
        GameArrivals d = new GameArrivals(base, new Random(1));
        assertEquals(0, d.landingFuels(481).length);
        assertEquals(0, d.takeoffCount(481));
    }

    static void assertBetween(double v, double lo, double hi) {
        assertTrue(v >= lo && v <= hi, v + " not in [" + lo + ", " + hi + "]");
    }

    @Test
    void planeTypeKoreanNames() {
        assertEquals("소형", PlaneType.SMALL.nameKo());
        assertEquals("중형", PlaneType.MEDIUM.nameKo());
        assertEquals("대형", PlaneType.LARGE.nameKo());
    }
}
