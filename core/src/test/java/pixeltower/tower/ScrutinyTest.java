package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 국제 공항부터 사고는 외신 보도: 평판이 더 깎이고, 잠시 소티량·골드가 줄어든다 */
class ScrutinyTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        return new Tower(q, c, 1);
    }

    Career at(int tier) {
        Career c = Career.start(1);
        c.tier = tier;
        c.rep = 1_000_000;
        return c;
    }

    int divert(Tower t, Career c) {
        int before = c.rep;
        t.spawnLanding(PlaneType.SMALL, 1);
        run(t, 1.5);
        return before - c.rep;
    }

    @Test
    void domesticAirportHasNoForeignPenalty() {
        Career c = at(1);
        Tower t = quiet(c);
        assertEquals(Math.round(b.repDivert * b.tierRepMul[1]), divert(t, c));
        assertEquals(0, t.scrutiny(), 1e-9);
    }

    @Test
    void internationalLosesMoreAndStartsScrutiny() {
        Career c = at(2);
        Tower t = quiet(c);
        assertEquals(Math.round(b.repDivert * b.tierRepMul[2] * b.foreignLossMul[2]), divert(t, c));
        assertTrue(t.scrutiny() > b.scrutinyTime - 1);
        assertEquals(t.stats().interval * b.scrutinyInterval, t.currentInterval(), 1e-9);
        run(t, b.scrutinyTime);
        assertEquals(0, t.scrutiny(), 1e-9);
        assertEquals(t.stats().interval, t.currentInterval(), 1e-9);
    }

    @Test
    void scrutinyCutsGold() {
        Career calm = at(2), watched = at(2);
        Tower a = quiet(calm), w = quiet(watched);
        divert(w, watched);
        int ga = handle(a, calm), gw = handle(w, watched);
        assertEquals(Math.round(ga * b.scrutinyGold), gw, 1);
    }

    int handle(Tower t, Career c) {
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(p.id(), 0);
        int before = c.gold;
        run(t, b.runwayTime + 0.1);
        return c.gold - before;
    }

    @Test
    void pressControlKeepsItOutOfTheNews() {
        Career c = at(2);
        c.skills.put(Skills.PRESS, 1);
        Tower t = quiet(c);
        divert(t, c);
        assertEquals(0, t.scrutiny(), 1e-9);
    }
}
