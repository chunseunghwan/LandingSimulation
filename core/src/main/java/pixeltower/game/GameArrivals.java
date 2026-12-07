package pixeltower.game;

import pixeltower.model.AirPort;

import java.util.Random;

/** 게임 도착: 착륙·이륙 수는 포아송, 착륙기 연료는 일반/연료 부족 두 범위에서 균등 */
public final class GameArrivals implements AirPort.Arrivals {
    private final GameRules rules;
    private final Random rand;
    private final java.util.function.DoubleSupplier rateMul;   // 러시아워 등 도착량 배율
    private int lastLandingCount;   // landingBurnRates가 landingFuels를 다시 부르면 난수를 또 뽑으므로 기억해 둔다

    public GameArrivals(GameRules rules, Random rand) { this(rules, rand, () -> 1.0); }

    public GameArrivals(GameRules rules, Random rand, java.util.function.DoubleSupplier rateMul) {
        this.rules = rules;
        this.rand = rand;
        this.rateMul = rateMul;
    }

    @Override
    public int[] landingFuels(int t) {
        if (t > rules.shiftTicks()) { lastLandingCount = 0; return new int[0]; }
        int[] f = new int[poisson(rules.landingRate() * rateMul.getAsDouble())];
        lastLandingCount = f.length;
        for (int i = 0; i < f.length; i++) {
            boolean low = rand.nextDouble() < rules.lowFuelChance();
            f[i] = low ? uniform(rules.lowFuelMin(), rules.lowFuelMax()) : uniform(rules.minLimit(), rules.maxLimit());
        }
        return f;
    }

    /** 모든 착륙기 연료 소모량 1 (직전 landingFuels(t)와 같은 길이) */
    @Override
    public int[] landingBurnRates(int t) {
        int[] r = new int[lastLandingCount];
        java.util.Arrays.fill(r, 1);
        return r;
    }

    @Override
    public int takeoffCount(int t) {
        if (t > rules.shiftTicks()) return 0;
        return poisson(rules.takeoffRate() * rateMul.getAsDouble());
    }

    private int uniform(int lo, int hi) { return lo + rand.nextInt(hi - lo + 1); }

    /** Knuth 알고리즘: 균등 난수를 곱해 e^−λ 아래로 내려갈 때까지 센다 만들어 잠사*/
    private int poisson(double lambda) {
        double limit = Math.exp(-lambda), p = 1;
        int k = 0;
        do { k++; p *= rand.nextDouble(); } while (p > limit);
        return k - 1;
    }
}
