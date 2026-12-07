package pixeltower.game;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** 설계 §5.4·§10: 사람 손 속도의 봇이 적당한 근무 수 안에 메가 허브까지 가는지 (진행 곡선) */
class ProgressionTest {
    /** 처리 능력·수익 위주로 사는 순서 (가장 싼 것부터) */
    static final int[] PRIORITY = {3, 1, 2, 12, 28, 7, 17, 13, 18, 19, 23, 20, 8, 10, 27, 26, 25, 24, 30, 14, 15, 16, 21, 22, 4, 6, 5, 9, 29};

    record Run(int shifts, int failures, List<String> log) {}

    static Run play(long seed, boolean buys, int maxShifts) { return play(seed, buys, maxShifts, true); }

    static Run play(long seed, boolean buys, int maxShifts, boolean active) {
        Career c = new Career(seed);
        List<String> log = new ArrayList<>();
        int failures = 0, attempt = 0, shifts = 0;
        while (c.tier < Tiers.MAX && shifts < maxShifts) {
            Shift s = new Shift(GameRules.base(), c.loadout(), c.seedForShift() + attempt * 101L);
            while (!s.over()) { if (active) ShiftBalanceTest.activeBot(s, 1); else ShiftBalanceTest.instantBot(s); s.step(); }
            shifts++;
            if (s.gameOver()) { c.failShift(); failures++; attempt++; continue; }
            attempt = 0;
            Settlement st = Settlement.of(s, c);
            c.finishShift(st, s);
            log.add("근무" + shifts + " 등급" + c.tier + " 처리" + (s.landed() + s.tookOff()) + " SP+" + st.sp() + " " + st.grade());
            if (!buys) continue;
            boolean bought = true;
            while (bought) {
                bought = false;
                if (c.buy(Upgrades.byId(Upgrades.EXPAND))) { bought = true; log.add("  → 승급 " + c.tier); continue; }
                Upgrade best = null;
                for (int id : PRIORITY) {
                    Upgrade u = Upgrades.byId(id);
                    if (c.canBuy(u) && (best == null || c.cost(u) < c.cost(best))) best = u;
                }
                // 확장 비용을 모으는 중이면 확장 비용을 남긴다
                int reserve = c.sortiesToNextTier() == 0 && c.tier < Tiers.MAX ? c.cost(Upgrades.byId(Upgrades.EXPAND)) : 0;
                if (best != null && c.sp - c.cost(best) >= reserve) { c.buy(best); bought = true; }
            }
        }
        return new Run(shifts, failures, log);
    }

    @Test
    /** 근무 4.5분 × 약 13근무 ≈ 1시간 (사람은 이 봇보다 느리게 직접 처리하므로 더 걸린다) */
    void reasonableBotReachesMegaHubIn11to16Shifts() {
        double sum = 0;
        for (long seed = 1; seed <= 3; seed++) {
            Run r = play(seed, true, 60);
            System.out.println("PROG seed " + seed + ": " + r.shifts() + " shifts, failures " + r.failures());
            r.log().forEach(l -> System.out.println("PROG   " + l));
            sum += r.shifts();
        }
        double avg = sum / 3;
        assertTrue(avg >= 11 && avg <= 16, "평균 " + avg + "근무");
    }

    @Test
    void passivePlayerProgressesSlower() {
        Run active = play(1, true, 60), passive = play(1, true, 60, false);
        assertTrue(passive.shifts() >= active.shifts() + 4, "직접 " + active.shifts() + " / 긴급만 " + passive.shifts());
    }

    @Test
    void noUpgradeBotNeverExpands() {
        Run r = play(1, false, 40);
        assertEquals(40, r.shifts());
    }
}
