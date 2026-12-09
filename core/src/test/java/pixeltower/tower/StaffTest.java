package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 요청서 v2 §3.5: 자동 처리는 직원만. 직원 1명 = 활주로 1개. 처리 순서는 자동 관제 알고리즘 능력치 */
class StaffTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        return new Tower(q, c, 1);
    }

    @Test
    void staffHandlesPlanesOnItsRunwayAfterReactionTime() {
        Career c = Career.start(1);
        c.staff = 1;
        Tower t = quiet(c);
        assertTrue(t.runway(0).staffed());
        assertFalse(t.runway(1).staffed());
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        run(t, b.staffDelay - 0.3);
        assertEquals(Plane.State.PARKED, p.state());
        run(t, 0.5);
        assertEquals(Plane.State.USING, p.state());
        assertEquals(0, p.runway());
        assertTrue(p.staffHandled());
    }

    @Test
    void staffHandledPlanesDoNotBuildCombo() {
        Career c = Career.start(1);
        c.staff = 1;
        Tower t = quiet(c);
        t.spawnTakeoff(PlaneType.SMALL);
        run(t, b.staffDelay + b.runwayTime + 0.5);
        assertEquals(1, c.dayProcessed);
        assertEquals(0, t.combo());
    }

    @Test
    void staffIgnoresPlayerSelectedPlaneAndInboundPlanes() {
        Career c = Career.start(1);
        c.staff = 1;
        Tower t = quiet(c);
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        t.reserve(p.id());
        run(t, b.staffDelay + 0.3);
        assertEquals(Plane.State.PARKED, p.state());
        assertEquals(Plane.State.INBOUND, l.state());
    }

    @Test
    void baselineIsFirstComeFirstServed() {
        Career c = Career.start(1);
        c.staff = 1;
        Tower t = quiet(c);
        Plane first = t.spawnTakeoff(PlaneType.SMALL);
        run(t, 0.1);
        t.spawnLanding(PlaneType.SMALL, 18);             // 나중에 왔지만 연료가 적다
        run(t, b.inboundTime + 0.1);                       // 진입 끝: 직원은 이미 first를 가져갔다
        assertEquals(Plane.State.DONE, first.state(), "FIFO");
    }

    @Test
    void fuelPriorityTakesEmergenciesFirst() {
        Career c = Career.start(1);
        c.staff = 1;
        c.skills.put(28, 2);                             // 연료 우선
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.staffDelay = 0.2;
        q.runwayTime = 7;                                // 막는 동안 urgent가 홀딩에 도착하도록
        Tower t = new Tower(q, c, 1);
        Plane blocker = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(blocker.id(), 0);                       // 활주로를 잠깐 막아 둔다
        Plane early = t.spawnTakeoff(PlaneType.SMALL);
        Plane urgent = t.spawnLanding(PlaneType.SMALL, 30);
        run(t, 7.1);                                      // 막힌 동안 urgent가 홀딩에 도착
        assertTrue(urgent.emergency() || urgent.fuel() < 30);
        run(t, 0.5);
        assertEquals(Plane.State.USING, urgent.state(), "연료 적은 착륙기 먼저");
        assertEquals(Plane.State.PARKED, early.state());
    }

    /** 두 직원 활주로가 동시에 준비됐을 때 누가 받는지 (알고리즘 레벨별) */
    int whoTakes(int algo) {
        Career c = Career.start(1);
        c.runways.add(false);
        c.staff = 2;
        if (algo > 0) c.skills.put(28, algo);
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        Tower t = new Tower(q, c, 1);
        Plane a = t.spawnTakeoff(PlaneType.SMALL);
        t.reserve(a.id());
        t.assign(a.id(), 0);
        t.reserve(-1);
        run(t, b.runwayTime + b.staffDelay + 0.5);        // R1은 방금 쓰였고, 둘 다 준비 완료
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        run(t, 0.2);
        return p.runway();
    }

    @Test
    void lruPicksTheRunwayRestedLongest() {
        assertEquals(0, whoTakes(0), "Baseline: 번호 순");
        assertEquals(1, whoTakes(1), "LRU: 더 오래 쉰 R2");
    }
}
