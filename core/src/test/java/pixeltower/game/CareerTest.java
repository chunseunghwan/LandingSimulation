package pixeltower.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CareerTest {
    @Test
    void buyDeductsAndLevels() {
        Career c = new Career(1);
        Upgrade u = Upgrades.byId(3);
        assertFalse(c.canBuy(u));
        c.sp = 1000;
        assertTrue(c.buy(u));
        assertEquals(1000 - u.cost(0), c.sp);
        assertEquals(1, c.level(3));
        assertTrue(c.buy(u));
        assertEquals(1000 - u.cost(0) - u.cost(1), c.sp);
        assertEquals(1.2, c.loadout().payoutMul, 1e-9);
    }

    @Test
    void lockedAndMaxedCannotBuy() {
        Career c = new Career(1);
        c.sp = 100_000;
        assertFalse(c.canBuy(Upgrades.byId(4)));        // 등급 3 해금
        assertTrue(c.buy(Upgrades.byId(27)));
        assertFalse(c.canBuy(Upgrades.byId(27)));       // 최대 1
    }

    @Test
    void expansionNeedsSorties() {
        Career c = new Career(1);
        c.sp = 100_000;
        Upgrade ex = Upgrades.byId(Upgrades.EXPAND);
        assertFalse(c.canBuy(ex));
        c.totalSorties = 799;
        assertFalse(c.canBuy(ex));
        c.totalSorties = 800;
        assertTrue(c.canBuy(ex));
    }

    @Test
    void expansionRaisesTier() {
        Career c = new Career(1);
        c.sp = 100_000;
        c.totalSorties = 100_000;
        for (int t = 2; t <= 6; t++) {
            assertTrue(c.buy(Upgrades.byId(Upgrades.EXPAND)));
            assertEquals(t, c.tier);
            assertEquals(t, c.loadout().tier);
            assertEquals(t, c.bestTier);
        }
        assertFalse(c.canBuy(Upgrades.byId(Upgrades.EXPAND)));
    }

    @Test
    void finishAndFailShift() {
        Career c = new Career(1);
        Shift s = ShiftBalanceTest.run(1, ShiftBalanceTest.Bot.ACTIVE);
        Settlement st = Settlement.of(s, c);
        c.finishShift(st, s);
        assertEquals(2, c.shiftNo);
        assertEquals(st.sp(), c.sp);
        assertEquals(s.landed() + s.tookOff(), c.totalSorties);
        assertEquals(1, c.streak);
        assertEquals(1, c.longestStreak);
        c.failShift();
        assertEquals(0, c.streak);
        assertEquals(1, c.longestStreak);
        assertEquals(2, c.shiftNo);
    }

    @Test
    void nightOnEvenShiftsFromTier5() {
        Career c = new Career(1);
        c.shiftNo = 2;
        assertFalse(c.night());
        c.tier = 5;
        assertTrue(c.night());
        assertTrue(c.loadout().night);
        c.shiftNo = 3;
        assertFalse(c.night());
    }

    @Test
    void seedDeterministicPerShift() {
        Career a = new Career(42), b = new Career(42);
        assertEquals(a.seedForShift(), b.seedForShift());
        b.shiftNo++;
        assertNotEquals(a.seedForShift(), b.seedForShift());
    }
}
