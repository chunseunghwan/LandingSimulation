package pixeltower.policy;

import org.junit.jupiter.api.Test;
import pixeltower.model.AirPlane;
import pixeltower.model.Runway;

import static org.junit.jupiter.api.Assertions.*;

class FuelPriorityPolicyTest {

    @Test
    void servesLowestFuelHead() {
        Runway r = new Runway(1, true);
        AirPlane a = AirPlane.landing(0, 30), b = AirPlane.landing(0, 12);
        r.landingQueues().get(0).offer(a);
        r.landingQueues().get(0).offer(AirPlane.landing(0, 40));   // 큐1이 더 길어도
        r.landingQueues().get(1).offer(b);
        assertSame(b, new FuelPriorityPolicy().serve(r));
    }

    @Test
    void takeoffWhenTakeoffQueueMuchLonger() {
        Runway r = new Runway(1, true);
        r.landingQueues().get(0).offer(AirPlane.landing(0, 30));
        AirPlane t = AirPlane.takeoff(0);
        r.takeoffQueue().offer(t);
        r.takeoffQueue().offer(AirPlane.takeoff(0));
        r.takeoffQueue().offer(AirPlane.takeoff(0));
        assertSame(t, new FuelPriorityPolicy().serve(r));
    }

    @Test
    void landsWhenTakeoffQueueNotMuchLonger() {
        Runway r = new Runway(1, true);
        AirPlane a = AirPlane.landing(0, 30);
        r.landingQueues().get(0).offer(a);
        r.takeoffQueue().offer(AirPlane.takeoff(0));
        r.takeoffQueue().offer(AirPlane.takeoff(0));
        assertSame(a, new FuelPriorityPolicy().serve(r));
    }

    @Test
    void takeoffOnlyRunwayTakesOff() {
        Runway r = new Runway(3, false);
        AirPlane t = AirPlane.takeoff(0);
        r.takeoffQueue().offer(t);
        assertSame(t, new FuelPriorityPolicy().serve(r));
        assertEquals("연료 우선", new FuelPriorityPolicy().name());
    }
}
