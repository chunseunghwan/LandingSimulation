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
    void runwaysCappedByTier() {
        Career c = rich();
        assertTrue(Shop.buy(b, c, Shop.Item.RUNWAY));
        assertEquals(3, c.runways.size());
        assertFalse(c.runways.get(2));
        assertFalse(Shop.canBuy(b, c, Shop.Item.RUNWAY), "일반 공항 상한 3");
        assertFalse(Shop.buy(b, c, Shop.Item.RUNWAY_FAST));
        assertEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.RUNWAY));
    }

    @Test
    void sortieHasNoCap() {
        Career c = rich();
        c.gold = Integer.MAX_VALUE / 2;
        for (int i = 0; i < 15; i++) assertTrue(Shop.buy(b, c, Shop.Item.SORTIE), "레벨 " + i);
        assertEquals(15, c.sortie);
        assertNotEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.SORTIE));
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
        c.tier = b.tiers() - 1;
        c.rep = 100_000_000;
        assertEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.PROMOTE));
    }

    /** 등급: 일반 → 국내 → 국제 → 허브 → 메가 허브 → 스페이스. 승급 골드는 그 시점 보유 골드 수준 */
    @Test
    void sixTiersUpToSpace() {
        assertArrayEquals(new String[]{"일반 공항", "국내 공항", "국제 공항", "허브 공항", "메가 허브", "스페이스 공항"}, b.tierNames);
        assertEquals(200_000, b.tierGold[3], "평판 1만 → 허브: 20만 골드");
        assertEquals(3_000_000, b.tierGold[4], "평판 10만 → 메가 허브: 300만 골드");
        assertEquals(b.tiers(), b.tierRep.length);
        assertEquals(b.tiers(), b.tierRunways.length);
        assertEquals(b.tiers(), b.tierRepMul.length);
        assertEquals(b.tiers(), b.tierGoldMul.length);
        assertEquals(b.tiers(), b.foreignLossMul.length);
    }

    /** 골드 업그레이드도 등급 골드 배율만큼 비싸진다 (소티량만 비싸던 불균형 해소) */
    @Test
    void shopPricesScaleWithTier() {
        Career c = rich();
        int t0 = Shop.cost(b, c, Shop.Item.STAFF);
        c.tier = 3;
        assertEquals(Math.round(t0 * b.tierGoldMul[3]), Shop.cost(b, c, Shop.Item.STAFF), 1);
        for (int i = 0; i < 7; i++) c.runways.add(false);   // 활주로 9개 = 레벨 7
        c.staff = 7;
        assertTrue(Shop.cost(b, c, Shop.Item.STAFF) > 20_000, "직원 7레벨 (허브): " + Shop.cost(b, c, Shop.Item.STAFF));
        assertTrue(Shop.cost(b, c, Shop.Item.RUNWAY) > 15_000, "활주로 10번째 (허브): " + Shop.cost(b, c, Shop.Item.RUNWAY));
    }
}
