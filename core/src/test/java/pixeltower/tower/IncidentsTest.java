package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 기존 명세 유지(요청서에 언급 없음): 긴급 유형, 화재 → 소방차, 조류 충돌 → 잔해, 러시·안개·측풍·VIP */
class IncidentsTest {
    final Balance b = Balance.defaults();

    Balance quietBalance() {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        return q;
    }

    Career tier(int t) {
        Career c = Career.start(1);
        c.tier = t;
        c.rep = 500;
        return c;
    }

    /** 결함 하나를 강제로 선언하고 착륙시킨다 */
    Plane landWithFault(Tower t, EmergencyKind k) {
        Plane p = t.spawnLanding(PlaneType.SMALL, 40);
        t.incidents().declare(p, k);
        assertTrue(p.emergency());
        assertEquals(k, p.fault().kind());
        assertEquals(AssignResult.OK, t.assign(p.id(), 0));
        run(t, b.runwayTime + 0.2);
        return p;
    }

    @Test
    void faultsAppearOnlyFromUnlockTier() {
        Balance q = quietBalance();
        q.faultChance = 1;
        Tower low = new Tower(q, tier(0), 1);
        for (int i = 0; i < 20; i++) low.incidents().maybeFault(low.spawnLanding(PlaneType.SMALL, 40));
        assertTrue(low.planes().stream().noneMatch(p -> p.fault() != null));
        Tower high = new Tower(q, tier(1), 1);
        Plane p = high.spawnLanding(PlaneType.SMALL, 40);
        high.incidents().maybeFault(p);
        assertNotNull(p.fault());
        assertTrue(p.fuel() <= p.fault().kind().countdown());
    }

    @Test
    void engineFireClosesRunwayUntilTruckPutsItOut() {
        Tower t = new Tower(quietBalance(), tier(1), 1);
        landWithFault(t, EmergencyKind.ENGINE_FIRE);
        assertTrue(t.runway(0).fire() > 0);
        assertTrue(t.runway(0).closed());
        assertTrue(t.dispatchTruck(0));
        assertFalse(t.dispatchTruck(0), "이미 출동");
        run(t, b.truckTime + 0.2);
        assertFalse(t.runway(0).closed());
    }

    @Test
    void fireBurnsOutWithoutTruck() {
        Tower t = new Tower(quietBalance(), tier(1), 1);
        landWithFault(t, EmergencyKind.ENGINE_FIRE);
        run(t, b.fireClose - 1);
        assertTrue(t.runway(0).closed());
        run(t, 1.5);
        assertFalse(t.runway(0).closed());
    }

    @Test
    void birdStrikeLeavesDebrisToClick() {
        Career c = tier(1);
        Tower t = new Tower(quietBalance(), c, 1);
        landWithFault(t, EmergencyKind.BIRD_STRIKE);
        int n = t.runway(0).debris();
        assertTrue(n >= 2);
        int gold = c.gold;
        assertTrue(t.clearDebris(0));
        assertEquals(n - 1, t.runway(0).debris());
        assertTrue(c.gold > gold);
        run(t, b.debrisAutoClear + 0.2);
        assertEquals(0, t.runway(0).debris(), "청소팀이 결국 치운다");
    }

    @Test
    void medicalPaysForSpeed() {
        Career fast = tier(1), slow = tier(1);
        Tower a = new Tower(quietBalance(), fast, 1), z = new Tower(quietBalance(), slow, 1);
        landWithFault(a, EmergencyKind.MEDICAL);
        Plane p = z.spawnLanding(PlaneType.SMALL, 40);
        z.incidents().declare(p, EmergencyKind.MEDICAL);
        run(z, 15);
        z.assign(p.id(), 0);
        run(z, b.runwayTime + 0.2);
        assertTrue(fast.gold > slow.gold, fast.gold + " vs " + slow.gold);
    }

    @Test
    void rushRaisesArrivals() {
        Balance q = Balance.defaults();
        q.eventGapMin = q.eventGapMax = 1e9;
        Tower normal = new Tower(q, tier(1), 5), rush = new Tower(q, tier(1), 5);
        rush.incidents().start(Incidents.Kind.RUSH, 1e9);
        run(normal, 400);
        run(rush, 400);
        assertTrue(rush.arrivals() > normal.arrivals() * 1.3, rush.arrivals() + " vs " + normal.arrivals());
    }

    @Test
    void fogSlowsRunwayAndCrosswindClosesOne() {
        Tower t = new Tower(quietBalance(), tier(1), 1);
        t.incidents().start(Incidents.Kind.FOG, 30);
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(p.id(), 0);
        run(t, b.runwayTime + 0.2);
        assertEquals(Plane.State.USING, p.state(), "안개: 점유 시간 증가");
        Balance q = quietBalance();
        q.windChance = 1;
        Tower w = new Tower(q, tier(1), 1);
        w.incidents().start(Incidents.Kind.CROSSWIND, b.windLength);
        assertEquals(1, w.runways().stream().filter(Runway::closed).count());
        run(w, b.windLength + 0.2);
        assertEquals(0, w.runways().stream().filter(Runway::closed).count());
    }

    @Test
    void vipPaysBonusWhenHandledQuickly() {
        Career c = tier(2);
        c.runways.add(false);
        Tower t = new Tower(quietBalance(), c, 1);
        t.incidents().start(Incidents.Kind.VIP, 1);
        Plane v = t.spawnLanding(PlaneType.SMALL, 40);
        t.incidents().onArrival(v);
        assertTrue(t.incidents().isVip(v.id()));
        int before = c.gold;
        t.assign(v.id(), 0);
        run(t, b.runwayTime + 0.2);
        assertTrue(c.gold - before >= b.vipBonus * b.tierGoldMul[2]);
    }

    @Test
    void eventsStartOnTheirOwn() {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        Tower t = new Tower(q, tier(2), 3);
        run(t, b.eventGapMax * 3);
        assertTrue(t.drainEvents().stream().anyMatch(e -> e.kind() == TowerEvent.Kind.EVENT_START));
    }

    /** VIP를 시간 안에 처리하면 평판도 더 준다 (등급 배율 적용) */
    @Test
    void vipGivesExtraReputation() {
        Career c = tier(2);
        c.runways.add(false);
        c.rep = 5000;
        Tower t = new Tower(quietBalance(), c, 1);
        t.incidents().start(Incidents.Kind.VIP, 1);
        Plane v = t.spawnLanding(PlaneType.SMALL, 40);
        t.incidents().onArrival(v);
        int before = c.rep;
        t.assign(v.id(), 0);
        run(t, b.runwayTime + 0.2);
        assertEquals(Math.round((b.repNormal + b.vipRep) * b.tierRepMul[2]), c.rep - before);
    }
}
