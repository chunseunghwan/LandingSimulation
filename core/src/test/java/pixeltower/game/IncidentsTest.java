package pixeltower.game;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class IncidentsTest {
    Incidents inc = new Incidents(3, Loadout.base());

    @Test
    void fireClosesAndTruckShortens() {
        inc.fire(1);
        assertTrue(inc.closed(1));
        assertFalse(inc.closed(0));
        assertEquals(Incidents.Kind.FIRE, inc.kind(1));
        assertEquals(14, inc.remaining(1));
        assertFalse(inc.truckDispatched(1));
        assertTrue(inc.dispatchTruck(1));
        assertTrue(inc.truckDispatched(1));
        assertFalse(inc.dispatchTruck(1), "두 번 출동하지 않는다");
        assertEquals(3, inc.remaining(1));
        inc.tick(); inc.tick();
        assertTrue(inc.closed(1));
        inc.tick();
        assertFalse(inc.closed(1));
        assertEquals(Incidents.Kind.NONE, inc.kind(1));
        assertFalse(inc.dispatchTruck(0));
    }

    @Test
    void debrisClosesUntilAllClicked() {
        inc.debris(0, new Random(1));
        assertEquals(3, inc.debrisX(0).size());
        for (float x : inc.debrisX(0)) assertTrue(x >= 30 && x <= 290);
        assertTrue(inc.clickDebris(0, 2));
        assertTrue(inc.clickDebris(0, 0));
        assertTrue(inc.closed(0));
        assertFalse(inc.clickDebris(0, 5));
        assertTrue(inc.clickDebris(0, 0));
        assertFalse(inc.closed(0));
        assertFalse(inc.clickDebris(0, 0));
    }

    @Test
    void debrisAutoClears() {
        inc.debris(2, new Random(1));
        for (int i = 0; i < 19; i++) inc.tick();
        assertTrue(inc.closed(2));
        inc.tick();
        assertFalse(inc.closed(2));
        assertTrue(inc.debrisX(2).isEmpty());
    }

    @Test
    void crosswindClosesForTicksAndSkipsClosedRunway() {
        inc.crosswind(2, 5);
        assertEquals(Incidents.Kind.CROSSWIND, inc.kind(2));
        inc.fire(1);
        inc.crosswind(1, 50);
        assertEquals(Incidents.Kind.FIRE, inc.kind(1), "이미 폐쇄된 활주로는 그대로");
        for (int i = 0; i < 5; i++) inc.tick();
        assertFalse(inc.closed(2));
    }

    @Test
    void upgradesShortenClosures() {
        Loadout l = Loadout.base();
        l.fireClose = 8;
        l.truckTicks = 2;
        l.debrisAutoClear = 10;
        Incidents i2 = new Incidents(3, l);
        i2.fire(0);
        assertEquals(8, i2.remaining(0));
        i2.dispatchTruck(0);
        assertEquals(2, i2.remaining(0));
        i2.debris(1, new Random(2));
        assertEquals(10, i2.remaining(1));
    }
}
