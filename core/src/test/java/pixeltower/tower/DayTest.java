package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 요청서 v2 §2: 날짜 스테이지. 목표 15 + 5/일, 목표를 채워야 다음 날, SP는 다음 날로 넘어갈 때만 */
class DayTest {
    final Balance b = Balance.defaults();

    @Test
    void targetGrowsFivePerDay() {
        Career c = Career.start(1);
        assertEquals(15, c.target(b));
        c.day = 4;
        assertEquals(30, c.target(b));
    }

    @Test
    void cannotAdvanceBeforeTarget() {
        Career c = Career.start(1);
        c.dayProcessed = 14;
        assertFalse(c.canAdvance(b));
        assertThrows(IllegalStateException.class, () -> c.advanceDay(b, Stats.of(b, c)));
        c.dayProcessed = 15;
        assertTrue(c.canAdvance(b));
    }

    @Test
    void advancingPaysSpAndResetsTheDay() {
        Career c = Career.start(1);
        c.dayProcessed = 26;                    // 목표 15 + 추가 11 → SP 3 × 0.91 ≈ 3, 무사고 +1
        c.gold = 300;
        c.insuranceUsed = 1;
        c.massUsed = 2;
        Career.DaySummary s = c.advanceDay(b, Stats.of(b, c));
        assertEquals(4, s.sp());
        assertEquals(4, c.sp);
        assertEquals(26, s.processed());
        assertEquals(2, c.day);
        assertEquals(0, c.dayProcessed);
        assertEquals(0, c.insuranceUsed);
        assertEquals(0, c.massUsed);
        assertEquals(c.gold, c.dayGoldStart);
    }

    @Test
    void wagesBonusAndPerformanceMultiplier() {
        Career c = Career.start(1);
        c.dayProcessed = 15;
        c.gold = 500;
        c.staff = 2;                             // 급여 2 × 15
        c.skills.put(8, 1);                      // 하루 마감 보너스 +60
        c.skills.put(10, 5);                     // 성과 평가 ×2
        Career.DaySummary s = c.advanceDay(b, Stats.of(b, c));
        assertEquals(30, s.wage());
        assertEquals(60, s.bonus());
        assertEquals(500 + 60 - 30, c.gold);
        assertEquals(5, s.sp(), "3 × 0.6 × 2 ≈ 4 + 무사고 1");
    }

    @Test
    void staffOnLockedRunwaysAreNotPaid() {
        Career c = Career.start(1);
        c.runways.add(false); c.runways.add(false); c.runways.add(false);   // 5개, 일반 공항은 3개만 열림
        c.staff = 5;                                                        // 국내 공항 때 고용
        c.gold = 1000;
        c.dayProcessed = 15;
        Career.DaySummary s = c.advanceDay(b, Stats.of(b, c));
        assertEquals(3 * b.staffWage, s.wage());
    }

    @Test
    void stayingOnTheSameDayKeepsEarning() {
        Career c = Career.start(1);
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        Tower t = new Tower(q, c, 1);
        for (int i = 0; i < 20; i++) {
            Plane p = t.spawnTakeoff(PlaneType.SMALL);
            t.assign(p.id(), 0);
            TowerTest.run(t, b.runwayTime + 0.2);
        }
        assertEquals(20, c.dayProcessed);
        assertEquals(1, c.day);
        assertTrue(c.canAdvance(b));
    }

    @Test
    void arrivalRateDoesNotRiseWithDays() {
        Career c = Career.start(1);
        c.day = 30;
        assertEquals(b.arrivalInterval, Stats.of(b, c).interval, 1e-9);
        c.sortie = 2;
        assertEquals(b.arrivalInterval * 0.64, Stats.of(b, c).interval, 1e-9);
    }
}
