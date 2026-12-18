package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 하루 SP는 날짜·추가 처리량 모두 포화: 1일 약 4, 10일은 잘해도 약 17, 계속 처리해도 상한을 못 넘음 */
class SpCurveTest {
    final Balance b = Balance.defaults();

    Career.DaySummary finish(int day, int cleanStreakBefore, double timesTarget) {
        Career c = Career.start(1);
        c.day = day;
        c.cleanStreak = cleanStreakBefore;
        c.dayProcessed = (int) Math.round(c.target(b) * timesTarget);
        return c.advanceDay(b, Stats.of(b, c));
    }

    @Test
    void firstDayIsAboutFour() {
        assertEquals(4, finish(1, 0, 1.5).sp());
        assertEquals(4, finish(1, 0, 100).sp(), "첫날은 아무리 많이 해도 4");
    }

    @Test
    void dayTenTopsOutAroundSeventeen() {
        assertEquals(17, finish(10, 9, 100).sp());
        assertEquals(12, finish(10, 9, 1).sp(), "목표만 채우면 12");
    }

    @Test
    void grindingOnOneDaySaturates() {
        int twice = finish(5, 4, 2).sp();
        int forever = finish(5, 4, 1000).sp();
        assertTrue(forever - twice <= 1, twice + " → " + forever);
    }

    @Test
    void laterDaysNeverExceedTheCeiling() {
        int max = (int) Math.round(b.spDayMax) + b.cleanSpCap;
        assertTrue(finish(500, 499, 1000).sp() <= max);
    }
}
