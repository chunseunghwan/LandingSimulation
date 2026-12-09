package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 무사고로 다음 날: 연속 무사고일만큼 골드 증가 + 추가 SP. 사고가 나면 0. 언론 통제(#31)는 사고를 지운다 */
class CleanStreakTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        return new Tower(q, c, 1);
    }

    @Test
    void cleanDaysGrowStreakAndPayExtraSp() {
        Career c = Career.start(1);
        c.dayProcessed = 15;
        Career.DaySummary s1 = c.advanceDay(b, Stats.of(b, c));
        assertEquals(1, c.cleanStreak);
        assertEquals(1, s1.cleanSp());
        assertEquals(2 + 1, s1.sp(), "1일 목표만: 3 × 0.6 ≈ 2");
        c.dayProcessed = c.target(b);
        Career.DaySummary s2 = c.advanceDay(b, Stats.of(b, c));
        assertEquals(2, c.cleanStreak);
        assertEquals(3 + 2, s2.sp(), "2일 목표만: 4.8 × 0.6 ≈ 3");
    }

    @Test
    void extraSpIsCapped() {
        Career c = Career.start(1);
        c.cleanStreak = 40;
        c.dayProcessed = 15;
        assertEquals(b.cleanSpCap, c.advanceDay(b, Stats.of(b, c)).cleanSp());
    }

    @Test
    void accidentResetsStreakAndCostsTheBonus() {
        Career c = Career.start(1);
        c.cleanStreak = 3;
        c.rep = 50;
        Tower t = quiet(c);
        t.spawnLanding(PlaneType.SMALL, 1);
        run(t, 1.5);
        assertEquals(0, c.cleanStreak);
        assertEquals(1, c.dayAccidents);
        c.dayProcessed = 15;
        Career.DaySummary s = c.advanceDay(b, Stats.of(b, c));
        assertEquals(0, s.cleanSp());
        assertEquals(0, c.cleanStreak);
        assertEquals(0, c.dayAccidents, "다음 날 초기화");
    }

    int goldForOne(Career c) {
        Tower t = quiet(c);
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(p.id(), 0);
        int before = c.gold;
        run(t, b.runwayTime + 0.1);
        return c.gold - before;
    }

    @Test
    void streakBoostsGold() {
        Career plain = Career.start(1);
        Career streak = Career.start(1);
        streak.cleanStreak = 4;
        int g0 = goldForOne(plain), g4 = goldForOne(streak);
        assertEquals(Math.round(g0 * (1 + 4 * b.cleanGold)), g4, 1);
        Career huge = Career.start(1);
        huge.cleanStreak = 1000;
        assertEquals(Math.round(g0 * (1 + b.cleanGoldCap * b.cleanGold)), goldForOne(huge), 1, "상한");
    }

    @Test
    void pressControlHushesAccidents() {
        Career c = Career.start(1);
        c.skills.put(Skills.PRESS, 1);
        c.cleanStreak = 2;
        c.rep = 50;
        Tower t = quiet(c);
        t.spawnLanding(PlaneType.SMALL, 1);
        run(t, 1.5);
        assertEquals(0, c.dayAccidents);
        assertEquals(2, c.cleanStreak);
        t.spawnLanding(PlaneType.SMALL, 1);
        run(t, 1.5);
        assertEquals(1, c.dayAccidents, "레벨 1: 하루 1회");
        assertEquals(0, c.cleanStreak);
    }

    /** 무사고로 다음 날: 평판도 연속일만큼 (상한 cleanGoldCap, 등급 배율) */
    @Test
    void cleanDaysAlsoGiveReputation() {
        Career c = Career.start(1);
        c.tier = 1;
        c.rep = 200;
        c.dayRepStart = 200;
        c.cleanStreak = 2;
        c.dayProcessed = c.target(b);
        Career.DaySummary s = c.advanceDay(b, Stats.of(b, c));
        int expect = (int) Math.round(b.cleanRep * 3 * b.tierRepMul[1]);
        assertEquals(expect, s.cleanRep());
        assertEquals(200 + expect, c.rep);
        assertEquals(expect, s.repDelta(), "하루 평판 변화에 포함");
        c.cleanStreak = 99;
        c.dayProcessed = c.target(b);
        assertEquals((int) Math.round(b.cleanRep * b.cleanGoldCap * b.tierRepMul[1]), c.advanceDay(b, Stats.of(b, c)).cleanRep());
    }

    @Test
    void accidentDayGivesNoReputationBonus() {
        Career c = Career.start(1);
        c.rep = 50;
        c.dayAccidents = 1;
        c.dayProcessed = 15;
        assertEquals(0, c.advanceDay(b, Stats.of(b, c)).cleanRep());
        assertEquals(50, c.rep);
    }
}
