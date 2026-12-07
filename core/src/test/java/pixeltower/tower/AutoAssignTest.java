package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 비행기를 클릭만 하면 비어 있는 알맞은 활주로로 자동으로 보낸다 */
class AutoAssignTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        return new Tower(q, c, 1);
    }

    @Test
    void takeoffPrefersTakeoffOnlyRunway() {
        Tower t = quiet(Career.start(1));                 // R1 겸용, R2 이륙 전용
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.OK, t.autoAssign(p.id()));
        assertEquals(1, p.runway());
        Plane q = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.OK, t.autoAssign(q.id()));
        assertEquals(0, q.runway(), "이륙 전용이 차 있으면 겸용");
    }

    @Test
    void landingUsesMixedRunwayAndEmergencyMayUseTakeoffOnly() {
        Tower t = quiet(Career.start(1));
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.OK, t.autoAssign(l.id()));
        assertEquals(0, l.runway());
        Plane n = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.NO_RUNWAY, t.autoAssign(n.id()), "겸용이 차 있고 일반 착륙기");
        assertTrue(n.waiting());
        Plane e = t.spawnLanding(PlaneType.SMALL, b.emergencyAt - 1);
        run(t, 0.1);
        assertEquals(AssignResult.OK, t.autoAssign(e.id()));
        assertEquals(1, e.runway());
    }

    @Test
    void noFreeRunwayCostsNothing() {
        Career c = Career.start(1);
        c.rep = 50;
        Tower t = quiet(c);
        t.autoAssign(t.spawnTakeoff(PlaneType.SMALL).id());
        t.autoAssign(t.spawnTakeoff(PlaneType.SMALL).id());
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.NO_RUNWAY, t.autoAssign(p.id()));
        assertEquals(50, c.rep);
        assertEquals(Plane.State.PARKED, p.state());
    }

    @Test
    void prefersUnstaffedThenLeastRecentlyUsed() {
        Career c = Career.start(1);
        c.runways.add(false);                              // R1 겸용, R2 이륙 전용, R3 겸용
        c.staff = 1;                                       // R1에 직원
        Tower t = quiet(c);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        t.reserve(l.id());
        assertEquals(AssignResult.OK, t.autoAssign(l.id()));
        assertEquals(2, l.runway(), "직원 없는 R3");
    }

    @Test
    void closedRunwaysAreSkipped() {
        Career c = Career.start(1);
        c.tier = 1;
        c.rep = 300;
        Tower t = quiet(c);
        t.incidents().start(Incidents.Kind.CROSSWIND, 30);
        int closed = t.runway(0).closed() ? 0 : 1;
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.OK, t.autoAssign(p.id()));
        assertNotEquals(closed, p.runway());
    }
}
