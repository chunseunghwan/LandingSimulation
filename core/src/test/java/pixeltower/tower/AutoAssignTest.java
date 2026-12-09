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
    void sendsToAFreeRunwayAndWaitsWhenAllBusy() {
        Tower t = quiet(Career.start(1));                 // R1, R2
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.OK, t.autoAssign(p.id()));
        assertEquals(0, p.runway());
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.OK, t.autoAssign(l.id()));
        assertEquals(1, l.runway());
        Plane n = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.NO_RUNWAY, t.autoAssign(n.id()));
        assertTrue(n.waiting());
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
        c.runways.add(false);                              // R1, R2, R3
        c.staff = 1;                                       // R1에 직원
        Tower t = quiet(c);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        t.reserve(l.id());
        assertEquals(AssignResult.OK, t.autoAssign(l.id()));
        assertEquals(1, l.runway(), "직원 없는 활주로 중 번호 순");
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
