package pixeltower.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettlementTest {
    @Test
    void settlementLinesAndGrade() {
        Shift s = ShiftBalanceTest.run(2, ShiftBalanceTest.Bot.ACTIVE);
        Career c = new Career(1);
        Settlement st = Settlement.of(s, c);
        assertEquals(6, st.lines().size());
        assertEquals(s.coins(), st.lines().get(0).value());
        assertEquals(s.manualCount() * 3, st.lines().get(1).value());
        assertEquals(s.emergenciesHandled() * 25, st.lines().get(2).value());
        assertEquals(s.perfectCount() * 5, st.lines().get(3).value());
        assertEquals(s.scoring().bestCombo() * 10, st.lines().get(4).value());
        assertEquals(150, st.lines().get(5).value());
        assertEquals(st.lines().stream().mapToInt(Settlement.Line::value).sum(), st.total());
        assertEquals(Math.round(st.total() * 0.02), st.sp());
        c.levels.put(10, 2);
        assertEquals(Math.round(st.total() * 0.02 * 1.2), Settlement.of(s, c).sp());
    }

    @Test
    void gradeThresholds() {
        assertEquals('S', Settlement.grade(2400, 100));
        assertEquals('A', Settlement.grade(1920, 100));
        assertEquals('B', Settlement.grade(1500, 100));
        assertEquals('C', Settlement.grade(1200, 100));
        assertEquals('D', Settlement.grade(1199, 100));
        assertEquals('D', Settlement.grade(0, 0));
    }

    @Test
    void activePlayGradesHigherThanPassive() {
        Career c = new Career(1);
        char a = Settlement.of(ShiftBalanceTest.run(3, ShiftBalanceTest.Bot.ACTIVE), c).grade();
        char p = Settlement.of(ShiftBalanceTest.run(3, ShiftBalanceTest.Bot.EMERGENCY_ONLY), c).grade();
        assertTrue("SABCD".indexOf(a) < "SABCD".indexOf(p), a + " vs " + p);
    }
}
