package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.AirportConfig;
import pixeltower.model.RunwaySpec;

import static org.junit.jupiter.api.Assertions.*;

class TiersTest {
    @Test
    void tierRunwayCounts() {
        int[] want = {3, 3, 4, 5, 6, 8};
        for (int t = 1; t <= 6; t++) {
            assertEquals(want[t - 1], Tiers.runways(t));
            assertEquals(want[t - 1], Tiers.config(t).runways().size());
            assertFalse(Tiers.nameKo(t).isEmpty());
            assertTrue(Tiers.background(t, false).startsWith("backgrounds/tier" + t));
        }
    }

    @Test
    void tier1And2AreAssignmentConfig() {
        assertEquals(AirportConfig.assignment(), Tiers.config(1));
        assertEquals(AirportConfig.assignment(), Tiers.config(2));
    }

    @Test
    void tierConfigLastRunwayTakeoffOnly() {
        for (int t = 3; t <= 6; t++) {
            AirportConfig c = Tiers.config(t);
            int n = c.runways().size();
            assertEquals(new RunwaySpec(false, 0, true), c.runways().get(n - 1));
            for (int i = 0; i < n - 1; i++) assertEquals(new RunwaySpec(true, 2, true), c.runways().get(i));
        }
    }

    @Test
    void sortieThresholds() {
        assertEquals(800, Tiers.sortiesFor(2));
        assertEquals(13500, Tiers.sortiesFor(6));
        assertEquals(Integer.MAX_VALUE, Tiers.sortiesFor(7));
        assertFalse(Tiers.unlocks(3).isEmpty());
    }

    @Test
    void loadoutUsesTierConfig() {
        Loadout l = Loadout.base();
        l.tier = 5;
        assertEquals(6, l.config().runways().size());
        Shift s = new Shift(GameRules.base(), l, 1);
        for (int i = 0; i < 30; i++) s.step();
        assertEquals(6, s.airport().runways().size());
    }
}
