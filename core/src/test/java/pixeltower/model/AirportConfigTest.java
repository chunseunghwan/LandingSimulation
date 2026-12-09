package pixeltower.model;

import org.junit.jupiter.api.Test;
import pixeltower.policy.BaselinePolicy;
import pixeltower.policy.LruPolicy;
import pixeltower.policy.SchedulingPolicy;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AirportConfigTest {

    static final AirportConfig FOUR = new AirportConfig(List.of(
            new RunwaySpec(true, 2, true), new RunwaySpec(false, 0, true),
            new RunwaySpec(true, 2, true), new RunwaySpec(false, 0, true)));

    static List<Runway> build(AirportConfig c) {
        List<Runway> rw = new ArrayList<>();
        for (int i = 0; i < c.runways().size(); i++) rw.add(new Runway(i + 1, c.runways().get(i)));
        return rw;
    }

    @Test
    void assignmentConfigMatchesOldLayout() {
        AirportConfig c = AirportConfig.assignment();
        assertEquals(3, c.runways().size());
        assertEquals(4, c.runways().stream().mapToInt(RunwaySpec::landingQueues).sum());
        assertEquals(3, c.runways().stream().filter(RunwaySpec::hasTakeoffQueue).count());
        assertFalse(c.runways().get(2).canLand());
    }

    @Test
    void defaultEmergencyOrderUnchanged() {
        List<Runway> rw = build(AirportConfig.assignment());
        BaselinePolicy base = new BaselinePolicy();
        assertArrayEquals(new int[]{2}, base.emergencyOrder(rw, 1));
        assertArrayEquals(new int[]{2, 0, 1}, base.emergencyOrder(rw, 5));
        assertArrayEquals(new int[]{2}, new LruPolicy().emergencyOrder(rw, 1));
    }

    @Test
    void takeoffOnlyRunwaysFirst() {
        assertArrayEquals(new int[]{1, 3, 0, 2}, new BaselinePolicy().emergencyOrder(build(FOUR), 4));
    }

    @Test
    void fourRunwayAirportConservesPlanes() {
        ArrivalPlan plan = new ArrivalPlan(7, 1000, 3);
        for (SchedulingPolicy pol : new SchedulingPolicy[]{new BaselinePolicy(), new LruPolicy()}) {
            AirPort ap = new AirPort(plan, pol, FOUR, new AutoEmergencyHandler());
            assertEquals(4, ap.runways().size());
            int cap = plan.lastTime() + 100_000;
            while (ap.getNow() < cap && (ap.getNow() < plan.lastTime() || !ap.isIdle())) ap.step();
            Statistics s = ap.getStats();
            assertTrue(ap.isIdle(), pol.name());
            assertEquals(plan.landingTotal(), s.getLands() + s.getCrashes(), pol.name());
            assertEquals(plan.takeoffTotal(), s.getTakeoffs(), pol.name());
        }
    }

    @Test
    void runwaysViewIsReadOnly() {
        AirPort ap = new AirPort(new ArrivalPlan(1, 10, 3), new BaselinePolicy());
        assertEquals(3, ap.runways().size());
        assertThrows(UnsupportedOperationException.class, () -> ap.runways().clear());
    }
}
