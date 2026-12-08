package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 요청서 v2 §4.2 + 사용자 결정 1: 평판 증감 × 등급 배율, 면세점·시설 확대 보너스, 0 이하 강등 */
class ReputationTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        return new Tower(q, c, 1);
    }

    int handleOne(Tower t, boolean emergency) {
        Plane p = emergency ? t.spawnLanding(PlaneType.SMALL, b.emergencyAt - 2) : t.spawnTakeoff(PlaneType.SMALL);
        run(t, 0.1);
        int before = t.career().rep;
        assertEquals(AssignResult.OK, t.assign(p.id(), 0));
        run(t, b.runwayTime + 0.2);
        return t.career().rep - before;
    }

    @Test
    void normalAndRescueGains() {
        Career c = Career.start(1);
        c.rep = 50;
        Tower t = quiet(c);
        assertEquals(b.repNormal, handleOne(t, false));
        assertEquals(b.repRescue, handleOne(t, true));
    }

    @Test
    void gainsAndLossesScaleWithTier() {
        Career c = Career.start(1);
        c.tier = 2;                                 // 국제 공항 ×10
        c.runways.add(false);
        c.rep = 5000;
        Tower t = quiet(c);
        assertEquals(b.repNormal * 10, handleOne(t, false));
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        int before = c.rep;
        run(t, b.takeoffMaxWait + 0.5);
        assertEquals(Plane.State.CANCELLED, p.state());
        assertEquals(-Math.round(b.repCancel * 10 * b.foreignLossMul[2]), c.rep - before, "국제 공항: 외신 배율");
    }

    @Test
    void dutyFreeAndTerminalBoostEveryGain() {
        Career c = Career.start(1);
        c.rep = 50;
        c.dutyFree = 4;                             // +60%
        c.terminal = 4;                             // +40%
        Tower t = quiet(c);
        assertEquals(b.repRescue * 2, handleOne(t, true));
    }

    @Test
    void failuresCostReputation() {
        Career c = Career.start(1);
        c.rep = 80;
        Tower t = quiet(c);
        t.spawnLanding(PlaneType.SMALL, 3);
        run(t, 4);
        assertEquals(80 - b.repDivert, c.rep);
        Plane a = t.spawnTakeoff(PlaneType.SMALL), l = t.spawnLanding(PlaneType.SMALL, 40);
        t.assign(a.id(), 0);
        t.assign(l.id(), 0);
        assertEquals(80 - b.repDivert - b.repMistake, c.rep);
    }

    @Test
    void lowestTierStopsAtZero() {
        Career c = Career.start(1);
        c.rep = 4;
        Tower t = quiet(c);
        t.spawnLanding(PlaneType.SMALL, 2);
        run(t, 3);
        assertEquals(0, c.rep);
        assertEquals(0, c.tier);
    }

    @Test
    void zeroReputationDemotesAndLocksRunways() {
        Career c = Career.start(1);
        c.tier = 1;                                 // 국내 공항: 활주로 5
        c.runways.add(false); c.runways.add(false); c.runways.add(false);
        c.rep = 5;
        Tower t = quiet(c);
        assertFalse(t.runway(4).locked());
        t.spawnLanding(PlaneType.SMALL, 2);
        run(t, 3);
        assertEquals(0, c.tier);
        assertEquals(50, c.rep);                    // 국내 승급 기준 100의 50%
        assertTrue(t.runway(3).locked() && t.runway(4).locked());
        assertFalse(t.runway(2).locked());
        assertTrue(t.drainEvents().stream().anyMatch(e -> e.kind() == TowerEvent.Kind.DEMOTED));
        assertEquals(AssignResult.CLOSED, t.assign(t.spawnTakeoff(PlaneType.SMALL).id(), 4));
    }

    @Test
    void insuranceBlocksLossesPerDay() {
        Career c = Career.start(1);
        c.rep = 50;
        c.skills.put(25, 1);
        Tower t = quiet(c);
        t.spawnLanding(PlaneType.SMALL, 2);
        run(t, 3);
        assertEquals(50, c.rep);
        t.spawnLanding(PlaneType.SMALL, 2);
        run(t, 3);
        assertEquals(50 - b.repDivert, c.rep);
    }
}
