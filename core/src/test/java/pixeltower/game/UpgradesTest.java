package pixeltower.game;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class UpgradesTest {

    @Test
    void thirtyUpgradesWithUniqueIds() {
        assertEquals(30, Upgrades.ALL.size());
        for (int i = 0; i < 30; i++) assertEquals(i + 1, Upgrades.ALL.get(i).id());
        Set<String> names = new HashSet<>();
        for (Upgrade u : Upgrades.ALL) {
            assertTrue(names.add(u.nameKo()), u.nameKo());
            assertTrue(u.maxLevel() >= 1 && u.baseCost() > 0 && u.unlockTier() >= 1 && u.unlockTier() <= 6);
            assertTrue(u.icon().startsWith("icons/"), u.icon());
        }
        for (Upgrade.Category c : Upgrade.Category.values())
            assertTrue(Upgrades.ALL.stream().anyMatch(u -> u.category() == c), c.toString());
    }

    @Test
    void costCurve() {
        Upgrade u = new Upgrade(99, Upgrade.Category.TRAFFIC, "x", "x", "x", 0, 100, 5, 1, "icons/x.png");
        assertEquals(100, u.cost(0));
        assertEquals(150, u.cost(1));
        assertEquals(225, u.cost(2));
    }

    @Test
    void emptyLevelsGiveBaseLoadout() {
        Loadout l = Upgrades.apply(1, Map.of());
        Loadout b = Loadout.base();
        assertEquals(b.autoDelay, l.autoDelay);
        assertEquals(b.payoutMul, l.payoutMul);
        assertEquals(b.algorithm, l.algorithm);
        assertEquals(1, l.tier);
    }

    @Test
    void effectsApply() {
        assertEquals(0.36, Upgrades.apply(1, Map.of(1, 3)).landingRateAdd, 1e-9);
        assertEquals(3, Upgrades.apply(1, Map.of(28, 2)).algorithm);
        assertEquals(2, Upgrades.apply(1, Map.of(28, 1)).algorithm);
        assertEquals(0, Upgrades.apply(1, Map.of(30, 2)).goAroundFuel);
        assertEquals(4, Upgrades.apply(1, Map.of(27, 1)).stripsPerColumn);
        assertEquals(2, Upgrades.apply(1, Map.of(12, 2)).autoDelay);
        assertEquals(2.5, Upgrades.apply(1, Map.of(7, 1)).comboCap, 1e-9);
        assertEquals(1.3, Upgrades.apply(1, Map.of(3, 3)).payoutMul, 1e-9);
        assertEquals(3, Upgrades.apply(1, Map.of(26, 2)).slowmoUses);
        assertEquals(14f, Upgrades.apply(1, Map.of(25, 2)).slowmoSeconds, 1e-6);
        assertEquals(4, Upgrades.apply(4, Map.of()).tier);
        assertEquals(30, Upgrades.apply(5, Map.of(29, 1)).assistantCooldown);
    }

    @Test
    void levelsClampToMax() {
        assertEquals(2, Upgrades.apply(1, Map.of(12, 9)).autoDelay);   // #12 최대 2
    }

    @Test
    void loadoutRulesApplyTrafficAndFuel() {
        Loadout l = Upgrades.apply(4, Map.of(1, 1, 19, 2, 18, 2));
        GameRules r = l.rules(GameRules.base());
        assertEquals(0.9 * Tiers.trafficBase(4) + 0.12, r.landingRate(), 1e-9);
        assertEquals(30, r.minLimit());
        assertEquals(0.015 * 0.5, r.lowFuelChance(), 1e-9);
        assertEquals(GameRules.base(), Loadout.base().rules(GameRules.base()));
    }

    @Test
    void largeAndCargoShares() {
        Loadout l = Loadout.base();
        int large = 0, cargo = 0;
        for (int id = 1; id <= 4000; id++) { if (l.planeType(id) == PlaneType.LARGE) large++; if (l.planeType(id) == PlaneType.CARGO) cargo++; }
        assertEquals(0, cargo);
        assertEquals(600, large, 80);
        Loadout u = Upgrades.apply(3, Map.of(4, 2, 6, 3));
        large = 0; cargo = 0;
        for (int id = 1; id <= 4000; id++) { if (u.planeType(id) == PlaneType.LARGE) large++; if (u.planeType(id) == PlaneType.CARGO) cargo++; }
        assertEquals(1000, large, 100);
        assertEquals(600, cargo, 80);
    }

    @Test
    void assistantLandsFuelCardsForIdlePlayer() {
        int with = 0, without = 0;
        for (long seed = 1; seed <= 5; seed++) {
            Loadout a = Loadout.base();
            a.assistantCooldown = 10;
            Shift s = new Shift(GameRules.base(), a, seed), t = new Shift(GameRules.base(), Loadout.base(), seed);
            for (int i = 0; i < 200 && !s.over(); i++) s.step();
            for (int i = 0; i < 200 && !t.over(); i++) t.step();
            with += s.emergenciesHandled();
            without += t.emergenciesHandled();
        }
        assertEquals(0, without);
        assertTrue(with > 0);
    }

    @Test
    void shiftUsesLoadoutRules() {
        Loadout l = Upgrades.apply(1, Map.of(19, 1));
        assertEquals(27, new Shift(GameRules.base(), l, 1).rules().minLimit());
    }
}
