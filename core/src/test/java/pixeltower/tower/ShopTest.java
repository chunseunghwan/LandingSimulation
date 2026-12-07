package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 요청서 v2 §4.1·§5: 골드 상점(활주로·시설 확대·면세점·직원·소티량)과 승급 */
class ShopTest {
    final Balance b = Balance.defaults();

    Career rich() {
        Career c = Career.start(1);
        c.gold = 1_000_000;
        return c;
    }

    @Test
    void costsGrowOneAndAHalfPerLevel() {
        Career c = rich();
        assertEquals(b.costTerminal, Shop.cost(b, c, Shop.Item.TERMINAL));
        Shop.buy(b, c, Shop.Item.TERMINAL);
        assertEquals(Math.round(b.costTerminal * 1.5), Shop.cost(b, c, Shop.Item.TERMINAL));
        assertEquals(1_000_000 - b.costTerminal, c.gold);
    }

    @Test
    void runwaysCappedByTierAndTakeoffOnlyIsCheaper() {
        Career c = rich();
        assertEquals(Math.round(b.costRunway * b.takeoffRunwayDiscount), Shop.cost(b, c, Shop.Item.RUNWAY_TAKEOFF));
        assertTrue(Shop.buy(b, c, Shop.Item.RUNWAY_MIXED));
        assertEquals(3, c.runways.size());
        assertFalse(c.runways.get(2));
        assertFalse(Shop.canBuy(b, c, Shop.Item.RUNWAY_MIXED), "일반 공항 상한 3");
        assertFalse(Shop.buy(b, c, Shop.Item.RUNWAY_TAKEOFF));
        assertEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.RUNWAY_MIXED));
    }

    @Test
    void terminalAndDutyFreeHaveMaxLevels() {
        Career c = rich();
        for (int i = 0; i < 20; i++) { Shop.buy(b, c, Shop.Item.TERMINAL); Shop.buy(b, c, Shop.Item.DUTY_FREE); }
        assertEquals(b.maxTerminal, c.terminal);
        assertEquals(b.maxDutyFree, c.dutyFree);
    }

    @Test
    void staffLimitedToOpenRunways() {
        Career c = rich();
        assertTrue(Shop.buy(b, c, Shop.Item.STAFF));
        assertTrue(Shop.buy(b, c, Shop.Item.STAFF));
        assertFalse(Shop.buy(b, c, Shop.Item.STAFF));
        assertEquals(2, c.staff);
    }

    @Test
    void notEnoughGoldBlocks() {
        Career c = Career.start(1);
        c.gold = 50;
        assertEquals(Shop.Block.GOLD, Shop.block(b, c, Shop.Item.TERMINAL));
        assertFalse(Shop.buy(b, c, Shop.Item.TERMINAL));
        assertEquals(50, c.gold);
    }

    @Test
    void sortieSpeedsUpArrivals() {
        Career c = rich();
        Shop.buy(b, c, Shop.Item.SORTIE);
        assertEquals(8.0, Stats.of(b, c).interval, 1e-9);
    }

    @Test
    void promotionNeedsReputationAndGoldAndSpendsOnlyGold() {
        Career c = Career.start(1);
        c.gold = 600;
        c.rep = 99;
        assertEquals(Shop.Block.REP, Shop.block(b, c, Shop.Item.PROMOTE));
        c.rep = 100;
        c.gold = 499;
        assertEquals(Shop.Block.GOLD, Shop.block(b, c, Shop.Item.PROMOTE));
        c.gold = 600;
        assertTrue(Shop.buy(b, c, Shop.Item.PROMOTE));
        assertEquals(1, c.tier);
        assertEquals(1, c.bestTier);
        assertEquals(100, c.rep);
        assertEquals(100, c.gold);
    }

    @Test
    void promotionReopensLockedRunways() {
        Career c = rich();
        c.tier = 1;
        c.runways.add(false); c.runways.add(false); c.runways.add(false);   // 5개
        c.rep = 5;
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        Tower t = new Tower(q, c, 1);
        t.spawnLanding(PlaneType.SMALL, 2);
        run(t, 3);                                   // 강등 → R4·R5 잠김
        assertTrue(t.runway(4).locked());
        c.rep = 100;
        assertTrue(Shop.buy(b, c, Shop.Item.PROMOTE));
        t.refresh();
        assertFalse(t.runway(4).locked());
    }

    @Test
    void maxTierCannotPromote() {
        Career c = rich();
        c.tier = 4;
        c.rep = 1_000_000;
        assertEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.PROMOTE));
    }
}
