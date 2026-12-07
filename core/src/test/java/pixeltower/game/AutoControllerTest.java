package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.AirPlane;
import pixeltower.model.Runway;
import pixeltower.policy.BaselinePolicy;

import static org.junit.jupiter.api.Assertions.*;

class AutoControllerTest {
    int[] now = {0};

    AutoController auto(boolean blocked, AirPlane reserved) {
        return new AutoController(new BaselinePolicy(), () -> now[0], () -> 4, r -> blocked, p -> p == reserved);
    }

    @Test
    void waitsDelayTicks() {
        Runway r = new Runway(1, true);
        AirPlane p = AirPlane.landing(1, 30);
        r.landingQueues().get(0).offer(p);
        AutoController a = auto(false, null);
        now[0] = 4;
        assertNull(a.serve(r));
        now[0] = 5;
        assertSame(p, a.serve(r));
    }

    @Test
    void blockedRunwayNeverServes() {
        Runway r = new Runway(1, true);
        r.landingQueues().get(0).offer(AirPlane.landing(1, 30));
        now[0] = 50;
        assertNull(auto(true, null).serve(r));
    }

    @Test
    void reservedHeadBlocksAutoOnThatRunway() {
        Runway r = new Runway(1, true);
        AirPlane p = AirPlane.landing(1, 30);
        r.landingQueues().get(0).offer(p);
        r.takeoffQueue().offer(AirPlane.takeoff(1));
        now[0] = 50;
        assertNull(auto(false, p).serve(r));
        assertEquals("Baseline", auto(false, null).name());
    }
}
