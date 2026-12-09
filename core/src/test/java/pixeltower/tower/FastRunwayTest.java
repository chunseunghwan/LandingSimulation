package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 이륙 전용 활주로 대신 고속 활주로: 누구나 쓰고, 더 비싸고, 점유 시간이 짧다 */
class FastRunwayTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        return new Tower(q, c, 1);
    }

    @Test
    void startsWithTwoNormalRunwaysThatAnyoneCanUse() {
        Career c = Career.start(1);
        assertEquals(java.util.List.of(false, false), c.runways);
        Tower t = quiet(c);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        assertEquals(AssignResult.OK, t.assign(l.id(), 1), "착륙기도 R2에 내린다");
    }

    @Test
    void fastRunwayShortensOccupancy() {
        Career c = Career.start(1);
        c.runways.add(true);                                   // R3 고속
        Tower t = quiet(c);
        Plane fast = t.spawnTakeoff(PlaneType.SMALL);
        Plane slow = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(fast.id(), 2);
        t.assign(slow.id(), 0);
        assertTrue(t.runway(2).fast());
        run(t, b.runwayTime * b.fastRunwayTime + 0.1);
        assertEquals(Plane.State.DONE, fast.state());
        assertEquals(Plane.State.USING, slow.state());
    }

    @Test
    void fastRunwayCostsMore() {
        Career c = Career.start(1);
        c.gold = 1_000_000;
        assertEquals(b.costRunway, Shop.cost(b, c, Shop.Item.RUNWAY));
        assertEquals(Math.round(b.costRunway * b.fastRunwayCost), Shop.cost(b, c, Shop.Item.RUNWAY_FAST));
        assertTrue(Shop.buy(b, c, Shop.Item.RUNWAY_FAST));
        assertTrue(c.runways.get(2));
        assertEquals(Shop.Block.MAX, Shop.block(b, c, Shop.Item.RUNWAY), "일반 공항 상한 3");
    }

    @Test
    void autoAssignPrefersFastRunway() {
        Career c = Career.start(1);
        c.runways.add(true);
        Tower t = quiet(c);
        Plane l = t.spawnLanding(PlaneType.SMALL, 40);
        run(t, b.inboundTime + 0.1);
        assertEquals(AssignResult.OK, t.autoAssign(l.id()));
        assertEquals(2, l.runway());
    }

    @Test
    void oldTakeoffOnlySaveLetterLoadsAsFast(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        SaveStore store = new SaveStore(dir.resolve("s.properties"));
        Career c = Career.start(1);
        c.runways.set(1, true);
        store.save(c);
        String text = java.nio.file.Files.readString(dir.resolve("s.properties")).replace("runways=MF", "runways=MT");
        java.nio.file.Files.writeString(dir.resolve("s.properties"), text);
        assertEquals(java.util.List.of(false, true), store.load().runways);
    }
}
