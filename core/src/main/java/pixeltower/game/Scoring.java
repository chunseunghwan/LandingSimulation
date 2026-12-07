package pixeltower.game;

import pixeltower.model.Movement;

/**
 * 수당·콤보·PERFECT (설계 §4.3).
 * 자동 = 기종 수당 × 배율. 직접 = × 2 × 콤보 배율 (+ PERFECT 10 × 콤보 배율). 긴급 = (기종 + 보너스 + extra) × 콤보 배율.
 * 콤보는 직접 처리·긴급 착륙마다 +1 (계산 전에 올린다), comboWindow틱 동안 직접 처리가 없거나 breakCombo면 0.
 */
public final class Scoring {
    public static final int PERFECT_WAIT = 2, PERFECT_BONUS = 10;

    private final Loadout l;
    private final int emergencyBonus;
    private int combo, best, timer;

    public Scoring(Loadout l, int emergencyBonus) {
        this.l = l;
        this.emergencyBonus = emergencyBonus;
    }

    public int combo()          { return combo; }
    public int bestCombo()      { return best; }
    /** 콤보 남은 시간 0..1 */
    public float comboTimer()   { return combo == 0 ? 0 : (float) timer / l.comboWindow; }
    public double multiplier()  { return Math.min(l.comboCap, 1 + 0.1 * combo); }

    private double base(Movement m) {
        double b = l.planeType(m.plane().id()).payout() * l.payoutFactor();
        return m.kind() == Movement.Kind.TAKEOFF ? b * l.takeoffPayoutMul : b;
    }

    private void bump() {
        combo++;
        best = Math.max(best, combo);
        timer = l.comboWindow;
    }

    public ScoreEvent auto(Movement m) {
        return new ScoreEvent(m, (int) Math.round(base(m)), false, false, combo);
    }

    public ScoreEvent manual(Movement m, int waited) {
        bump();
        double mul = multiplier();
        boolean perfect = waited <= PERFECT_WAIT;
        int coins = (int) Math.round(base(m) * 2 * mul) + (perfect ? (int) Math.round(PERFECT_BONUS * mul) : 0);
        return new ScoreEvent(m, coins, true, perfect, combo);
    }

    public ScoreEvent emergency(Movement m, int extra) {
        bump();
        double coins = (l.planeType(m.plane().id()).payout() * l.payoutFactor() + emergencyBonus * l.rescueMul + extra) * multiplier();
        return new ScoreEvent(m, (int) Math.round(coins), false, false, combo);
    }

    /** 복행 등 기록만 (수당 0) */
    public ScoreEvent none(Movement m) { return new ScoreEvent(m, 0, false, false, combo); }

    /** 1틱 경과: 콤보 타이머 감소, 다 떨어지면 콤보 0 */
    public void tick() {
        if (combo == 0) return;
        if (--timer <= 0) { combo = 0; timer = 0; }
    }

    public void breakCombo() { combo = 0; timer = 0; }
}
