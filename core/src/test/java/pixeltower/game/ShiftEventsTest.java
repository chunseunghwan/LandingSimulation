package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.Movement;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.game.ShiftEvents.Kind.*;

class ShiftEventsTest {

    static Loadout tier(int t) {
        Loadout l = Loadout.base();
        l.tier = t;
        return l;
    }

    @Test
    void eventsRespectUnlocksAndBounds() {
        int[][] counts = {{}, {1, 2}, {1, 2}, {2, 3}, {2, 3}, {3, 4}, {3, 4}};
        for (int t = 1; t <= 6; t++) {
            Set<ShiftEvents.Kind> seen = EnumSet.noneOf(ShiftEvents.Kind.class);
            for (long seed = 1; seed <= 40; seed++) {
                List<ShiftEvents.Event> plan = ShiftEvents.plan(tier(t), new Random(seed), 480, 3);
                assertTrue(plan.size() >= counts[t][0] && plan.size() <= counts[t][1], "tier " + t + " " + plan);
                int last = -1;
                for (ShiftEvents.Event e : plan) {
                    assertTrue(e.start() >= 30 && e.start() <= 420, e.toString());
                    assertTrue(e.start() >= last);
                    last = e.start();
                    seen.add(e.kind());
                    if (e.kind() == CROSSWIND) assertTrue(e.runway() >= 0 && e.runway() < 3);
                }
            }
            if (t <= 2) assertEquals(EnumSet.of(RUSH), seen);
            if (t == 3) assertEquals(EnumSet.of(RUSH, CROSSWIND, FOG), seen);
            if (t >= 4) assertTrue(seen.contains(VIP));
        }
    }

    @Test
    void planDeterministicForSeed() {
        assertEquals(ShiftEvents.plan(tier(5), new Random(3), 480, 6), ShiftEvents.plan(tier(5), new Random(3), 480, 6));
    }

    @Test
    void rushRaisesArrivals() {
        GameRules r = GameRules.base();
        GameRules longShift = new GameRules(100_000, r.tickSeconds(), r.declareAt(), r.landingRate(), r.takeoffRate(),
                r.minLimit(), r.maxLimit(), r.lowFuelChance(), r.lowFuelMin(), r.lowFuelMax(), r.emergencyBonus(), r.startHour());
        GameArrivals plain = new GameArrivals(longShift, new Random(1)), rush = new GameArrivals(longShift, new Random(1), () -> 1.6);
        double a = 0, b = 0;
        for (int t = 1; t <= 5000; t++) {
            a += plain.landingFuels(t).length + plain.takeoffCount(t);
            b += rush.landingFuels(t).length + rush.takeoffCount(t);
        }
        assertEquals(1.6, b / a, 0.08);
    }

    @Test
    void activeEventsFollowWindow() {
        Shift s = new Shift(GameRules.base(), Loadout.base(), 2, List.of(new ShiftEvents.Event(RUSH, 3, 5, -1)));
        s.step(); s.step();
        assertTrue(s.activeEvents().isEmpty());
        s.step();
        assertEquals(RUSH, s.startedThisStep().get(0).kind());
        for (int i = 0; i < 5; i++) { assertEquals(1, s.activeEvents().size()); s.step(); }   // 틱 3..7
        assertTrue(s.activeEvents().isEmpty());
        assertEquals(1, s.forecast().size());
    }

    @Test
    void crosswindClosesRunway() {
        Shift s = new Shift(GameRules.base(), Loadout.base(), 2, List.of(new ShiftEvents.Event(CROSSWIND, 2, 20, 1)));
        s.step();
        assertFalse(s.incidents().closed(1));
        s.step();
        assertEquals(Incidents.Kind.CROSSWIND, s.incidents().kind(1));
    }

    @Test
    void fogSlowsAuto() {
        Shift s = new Shift(GameRules.base(), Loadout.base(), 4, List.of(new ShiftEvents.Event(FOG, 1, 200, -1)));
        int auto = 0;
        for (int i = 0; i < 150; i++) {
            ShiftBalanceTest.instantBot(s);
            s.step();
            for (ScoreEvent e : s.scoreEvents()) {
                Movement m = e.movement();
                if (e.manual() || m.kind() == Movement.Kind.EMERGENCY_LAND || m.kind() == Movement.Kind.GO_AROUND) continue;
                auto++;
                // 안개: 자동 관제 지연 4 + 2 → 선두가 6틱 기다려야 처리 (같은 활주로의 다른 큐 선두는 더 짧을 수 있어 착륙만 확인)
                if (m.kind() == Movement.Kind.TAKEOFF && !s.airport().runways().get(m.runwayIndex()).canLand())
                    assertTrue(s.tick() - m.plane().arrivalTime() >= 6, "waited " + (s.tick() - m.plane().arrivalTime()));
            }
        }
        assertTrue(auto > 50);
    }

    @Test
    void vipManualBonus() {
        Shift s = new Shift(GameRules.base(), Loadout.base(), 6, List.of(new ShiftEvents.Event(VIP, 2, 1, -1)));
        while (s.vipId() < 0) s.step();
        int id = s.vipId();
        Strip st = null;
        while (st == null) {
            for (Strip x : s.board().landing()) if (x.plane().id() == id) st = x;
            if (st == null) s.step();
        }
        int target = s.clearStrip(id, 0) == AssignResult.OK ? 0 : 1;
        if (target == 1) assertEquals(AssignResult.OK, s.clearStrip(id, 1));
        s.step();
        ScoreEvent e = s.scoreEvents().stream().filter(x -> x.movement().plane().id() == id).findFirst().orElseThrow();
        assertTrue(e.manual());
        int base = PlaneType.of(id).payout();
        int expected = (int) Math.round(base * 2 * 1.1) + (e.perfect() ? 11 : 0) + 100;
        assertEquals(expected, e.coins());
    }

    @Test
    void vipLatePenaltyOnce() {
        Loadout l = Loadout.base();
        l.autoDelay = 100;   // 아무도 처리하지 않는다
        Shift s = new Shift(GameRules.base(), l, 6, List.of(new ShiftEvents.Event(VIP, 2, 1, -1)));
        while (s.vipId() < 0) s.step();
        int penalties = 0;
        for (int i = 0; i < 14 && !s.over(); i++) {
            int before = s.coins();
            s.step();
            int sum = s.scoreEvents().stream().mapToInt(ScoreEvent::coins).sum();
            if (s.coins() - before == sum - 50) penalties++;
        }
        assertEquals(1, penalties);
        assertTrue(s.vipLate());
    }
}
