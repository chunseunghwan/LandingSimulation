package pixeltower.tower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 요청서 v2 §3: 실시간 엔진의 기본 규칙 (도착 간격, 상태, 활주로 점유, 자동 처리 없음) */
class TowerTest {
    final Balance b = Balance.defaults();

    static void run(Tower t, double seconds) {
        for (int i = 0; i < Math.round(seconds * 10); i++) t.update(0.1);
    }

    static Tower fresh(long seed) { return new Tower(Balance.defaults(), Career.start(seed), seed); }

    /** 테스트용: 도착을 끄고 비행기를 직접 넣는다 */
    static Tower quiet() {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        return new Tower(q, Career.start(1), 1);
    }

    @Test
    void arrivalsAverageAboutTenSeconds() {
        int total = 0;
        for (long seed = 1; seed <= 5; seed++) {
            Tower t = fresh(seed);
            run(t, 1000);
            total += t.arrivals();
        }
        double perRun = total / 5.0;
        assertTrue(perRun >= 85 && perRun <= 115, "1000초 도착 " + perRun);
    }

    @Test
    void landingReachesHoldingAfterInboundTime() {
        Tower t = quiet();
        Plane p = t.spawnLanding(PlaneType.SMALL, 45);
        assertEquals(Plane.State.INBOUND, p.state());
        run(t, b.inboundTime - 0.3);
        assertEquals(Plane.State.INBOUND, p.state());
        run(t, 0.5);
        assertEquals(Plane.State.HOLDING, p.state());
    }

    @Test
    void takeoffWaitsAtGate() {
        Tower t = quiet();
        Plane p = t.spawnTakeoff(PlaneType.MEDIUM);
        assertEquals(Plane.State.PARKED, p.state());
        run(t, 10);
        assertEquals(10, p.waited(), 0.01);
    }

    @Test
    void nothingIsHandledWithoutPlayerOrStaff() {
        Tower t = fresh(3);
        run(t, 300);
        assertEquals(0, t.career().dayProcessed);
        assertTrue(t.failures() > 0, "놓친 비행기가 있어야 한다");
    }

    @Test
    void assignOccupiesRunwayThenHandles() {
        Tower t = quiet();
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        assertEquals(AssignResult.OK, t.assign(p.id(), 0));
        assertEquals(Plane.State.USING, p.state());
        assertFalse(t.runwayFree(0));
        run(t, b.runwayTime - 0.2);
        assertEquals(Plane.State.USING, p.state());
        run(t, 0.4);
        assertEquals(Plane.State.DONE, p.state());
        assertTrue(t.runwayFree(0));
        assertEquals(1, t.career().dayProcessed);
        assertTrue(t.career().gold > 0);
    }

    @Test
    void busyRunwayIsAMistakeAndGoesAround() {
        Tower t = quiet();
        Plane a = t.spawnTakeoff(PlaneType.SMALL);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        t.assign(a.id(), 0);
        assertEquals(AssignResult.MISTAKE, t.assign(l.id(), 0));
        assertTrue(l.waiting());
        assertEquals(40 - b.goAroundFuelLoss, l.fuel(), 0.01);
    }

    @Test
    void landingCannotUseTakeoffOnlyRunwayUnlessEmergency() {
        Tower t = quiet();
        int takeoffOnly = 1;                                   // 시작: R1 겸용, R2 이륙 전용
        assertTrue(t.runway(takeoffOnly).takeoffOnly());
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.CANNOT_LAND, t.assign(l.id(), takeoffOnly));
        Plane e = t.spawnLanding(PlaneType.SMALL, b.emergencyAt - 1);
        run(t, 0.1);
        assertTrue(e.emergency());
        assertEquals(AssignResult.OK, t.assign(e.id(), takeoffOnly));
    }

    @Test
    void lowFuelBecomesEmergencyThenDiverts() {
        Tower t = quiet();
        Plane p = t.spawnLanding(PlaneType.SMALL, b.emergencyAt + 1);
        assertFalse(p.emergency());
        run(t, 1.2);
        assertTrue(p.emergency());
        run(t, b.emergencyAt);
        assertEquals(Plane.State.DIVERTED, p.state());
        assertFalse(t.planes().contains(p));
        assertEquals(1, t.failures());
    }

    @Test
    void takeoffCancelsAfterMaxWait() {
        Tower t = quiet();
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        run(t, b.takeoffMaxWait + 0.2);
        assertEquals(Plane.State.CANCELLED, p.state());
    }

    @Test
    void eventsReportHandledPlanes() {
        Tower t = quiet();
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(p.id(), 0);
        run(t, b.runwayTime + 0.2);
        List<TowerEvent> ev = t.drainEvents();
        assertTrue(ev.stream().anyMatch(e -> e.kind() == TowerEvent.Kind.HANDLED && e.planeId() == p.id()), ev.toString());
        assertTrue(t.drainEvents().isEmpty());
    }

    @Test
    void holdingSlotsAndGatesAreUnique() {
        Tower t = quiet();
        for (int i = 0; i < 6; i++) { t.spawnLanding(PlaneType.SMALL, 40); t.spawnTakeoff(PlaneType.SMALL); }
        assertEquals(6, t.planes().stream().filter(Plane::isLanding).mapToInt(Plane::slot).distinct().count());
        assertEquals(6, t.planes().stream().filter(p -> !p.isLanding()).mapToInt(Plane::slot).distinct().count());
    }
}
