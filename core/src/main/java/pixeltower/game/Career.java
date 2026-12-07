package pixeltower.game;

import java.util.Map;
import java.util.TreeMap;

/** 커리어 진행 상태: 근무를 거듭하며 SP를 모아 업그레이드하고 등급을 올린다 (설계 §5) */
public final class Career {
    public final long seed;
    public int tier = 1, shiftNo = 1, sp, totalSorties, bestTier = 1, streak, longestStreak;
    /** 업그레이드 id → 레벨 */
    public final Map<Integer, Integer> levels = new TreeMap<>();

    public Career(long seed) { this.seed = seed; }

    public int level(int id) { return levels.getOrDefault(id, 0); }

    /** 등급 5부터 짝수 근무는 야간 */
    public boolean night() { return tier >= 5 && shiftNo % 2 == 0; }

    public Loadout loadout() {
        Loadout l = Upgrades.apply(tier, levels);
        l.night = night();
        return l;
    }

    /** 다음 등급까지 남은 누적 처리 대수 (최고 등급이면 0) */
    public int sortiesToNextTier() {
        return tier >= Tiers.MAX ? 0 : Math.max(0, Tiers.sortiesFor(tier + 1) - totalSorties);
    }

    public int cost(Upgrade u) { return u.cost(u.id() == Upgrades.EXPAND ? tier - 1 : level(u.id())); }

    public boolean canBuy(Upgrade u) {
        if (u.unlockTier() > tier || sp < cost(u)) return false;
        if (u.id() == Upgrades.EXPAND) return tier < Tiers.MAX && totalSorties >= Tiers.sortiesFor(tier + 1);
        return level(u.id()) < u.maxLevel();
    }

    public boolean buy(Upgrade u) {
        if (!canBuy(u)) return false;
        sp -= cost(u);
        if (u.id() == Upgrades.EXPAND) {
            tier++;
            bestTier = Math.max(bestTier, tier);
        } else {
            levels.merge(u.id(), 1, Integer::sum);
        }
        return true;
    }

    public void finishShift(Settlement st, Shift s) {
        sp += st.sp();
        totalSorties += s.landed() + s.tookOff();
        shiftNo++;
        streak++;
        longestStreak = Math.max(longestStreak, streak);
    }

    /** 사고: 같은 근무를 처음부터 (번호·SP 그대로) */
    public void failShift() { streak = 0; }

    public long seedForShift() { return seed * 1_000_003L + shiftNo * 7919L + tier; }
}
