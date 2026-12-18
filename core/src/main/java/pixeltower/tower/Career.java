package pixeltower.tower;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 저장되는 진행 상태 (요청서 v2): 날짜, 등급(0 = 일반 공항), 골드·평판·SP, 시설, 능력치 레벨.
 * 엔진(Tower)이 골드·평판·처리 대수를 바꾸고, 상점(Shop)이 시설을 산다.
 */
public final class Career {
    public long seed;
    public int day = 1, tier = 0, gold = 0, rep = 0, sp = 0, bestTier = 0;
    /** 활주로 목록: true = 고속 활주로. 등급 상한을 넘는 뒤쪽 활주로는 잠긴다 */
    public final List<Boolean> runways = new ArrayList<>();
    public int terminal, dutyFree, staff, sortie;
    /** 능력치 id → 레벨 */
    public final Map<Integer, Integer> skills = new TreeMap<>();
    /** 오늘 처리 대수, 오늘 시작 때 골드·평판 (Day 완료 연출) */
    public int dayProcessed, dayGoldStart, dayRepStart;
    /** 오늘 쓴 안전 보험·일괄 관제 횟수 */
    public int insuranceUsed, massUsed;
    /** 연속 무사고일, 오늘 사고 수, 오늘 쓴 언론 통제 횟수 */
    public int cleanStreak, dayAccidents, pressUsed;
    public long totalHandled;

    public static Career start(long seed) {
        Career c = new Career();
        c.seed = seed;
        c.runways.add(false);      // R1
        c.runways.add(false);      // R2
        return c;
    }

    public int skill(int id) { return skills.getOrDefault(id, 0); }

    /** 오늘 목표 처리 대수 */
    public int target(Balance b) { return b.dayTarget + b.dayTargetStep * (day - 1); }

    public boolean canAdvance(Balance b) { return dayProcessed >= target(b); }

    /** 지금 등급에서 열 수 있는 활주로 수 */
    public int openRunways(Balance b) { return Math.min(runways.size(), b.tierRunways[tier]); }

    public boolean night(Balance b) { return tier >= b.nightFromTier && day % 2 == 0; }

    public boolean maxTier(Balance b) { return tier >= b.tiers() - 1; }

    /** Day 완료 연출 내용 */
    /** cleanSp = 무사고 보너스 SP (sp에 포함), cleanStreak = 넘어간 뒤 연속 무사고일 */
    public record DaySummary(int day, int processed, int goldEarned, int repDelta, int sp, int wage, int bonus,
                             int cleanSp, int cleanStreak, int cleanRep) {}

    /**
     * 하루 SP의 기본 몫(배율·무사고 보너스 전). 날짜와 추가 처리량 모두 포화함수라서
     * 하루를 넘기지 않고 계속 처리해도 상한을 넘지 못한다. 식은 Balance의 spDay* 주석 참고.
     */
    public static double baseSp(Balance b, int day, int extra, int target) {
        double cap = b.spDayMin + (b.spDayMax - b.spDayMin) * (1 - Math.exp(-(day - 1) / b.spDayTau));
        double ratio = Math.max(0, extra) / (double) Math.max(1, target);
        double perf = b.spFloor + (1 - b.spFloor) * (1 - Math.exp(-ratio / b.spExtraSoft));
        return cap * perf;
    }

    /** 무사고 연속 골드 배율 */
    public double cleanGoldMul(Balance b) { return 1 + b.cleanGold * Math.min(cleanStreak, b.cleanGoldCap); }

    /**
     * 다음 날로: SP 지급(날짜·추가 처리에 포화하는 기본 몫 × 성과 평가 + 무사고), 하루 마감 보너스, 직원 급여, 하루 횟수 초기화.
     * 목표를 못 채웠으면 IllegalStateException.
     */
    public DaySummary advanceDay(Balance b, Stats s) {
        if (!canAdvance(b)) throw new IllegalStateException("목표 미달");
        int extra = dayProcessed - target(b);
        boolean clean = dayAccidents == 0;
        if (clean) cleanStreak++;
        int cleanSp = clean ? Math.min(cleanStreak, b.cleanSpCap) : 0;
        int spGain = (int) Math.round(baseSp(b, day, extra, target(b)) * s.spMul) + cleanSp;
        int bonus = (int) Math.round(s.dayEndBonus * b.tierGoldMul[tier]);
        int wage = (int) Math.round(Math.min(staff, openRunways(b)) * b.staffWage * s.wageMul * b.tierGoldMul[tier]);
        int cleanRep = clean ? (int) Math.round(b.cleanRep * Math.min(cleanStreak, b.cleanGoldCap) * b.tierRepMul[tier]) : 0;
        rep += cleanRep;
        DaySummary sum = new DaySummary(day, dayProcessed, gold + bonus - dayGoldStart, rep - dayRepStart, spGain, wage, bonus,
                cleanSp, cleanStreak, cleanRep);
        sp += spGain;
        gold = Math.max(0, gold + bonus - wage);
        day++;
        dayProcessed = 0;
        insuranceUsed = massUsed = dayAccidents = pressUsed = 0;
        dayGoldStart = gold;
        dayRepStart = rep;
        return sum;
    }

    /** 평판 반영 결과 */
    public record RepChange(int applied, boolean demoted) {}

    /**
     * 평판 변경. 0 이하가 되면 한 단계 강등하고 평판 = 방금 잃은 등급 승급 기준 × demoteRepShare.
     * 최하 등급에서는 0 밑으로 내려가지 않는다.
     */
    public RepChange addRep(Balance b, int delta) {
        int before = rep;
        rep += delta;
        if (rep > 0) return new RepChange(delta, false);
        if (tier == 0) { rep = 0; return new RepChange(-before, false); }
        int lost = tier;
        tier--;
        rep = Math.max(1, (int) Math.round(b.tierRep[lost] * b.demoteRepShare));
        return new RepChange(delta, true);
    }

    public Career copy() {
        Career c = new Career();
        c.seed = seed; c.day = day; c.tier = tier; c.gold = gold; c.rep = rep; c.sp = sp; c.bestTier = bestTier;
        c.runways.addAll(runways);
        c.terminal = terminal; c.dutyFree = dutyFree; c.staff = staff; c.sortie = sortie;
        c.skills.putAll(skills);
        c.dayProcessed = dayProcessed; c.dayGoldStart = dayGoldStart; c.dayRepStart = dayRepStart;
        c.insuranceUsed = insuranceUsed; c.massUsed = massUsed; c.totalHandled = totalHandled;
        c.cleanStreak = cleanStreak; c.dayAccidents = dayAccidents; c.pressUsed = pressUsed;
        return c;
    }
}
