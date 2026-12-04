package pixeltower.model;

import java.util.*;

/**
 * 미리 생성해 둔 도착 시퀀스.
 * 같은 (시드, 비행기 수, 시간당 최대 도착)이면 항상 같은 도착이 나오므로
 * 여러 정책에 똑같은 입력을 줄 수 있다.
 *
 * - 시간마다 착륙기 0~maxPerStep대, 이륙기 0~maxPerStep대 도착
 * - 총 비행기 수(착륙+이륙)가 totalPlanes가 되면 도착 종료
 * - 착륙기: 소모량 1~MAX_BURN, 연료 소모량~MAX_FUEL (초기 제한시간 ≥ 1)
 */
public class ArrivalPlan implements AirPort.Arrivals {
    public static final int MAX_FUEL = 100;
    public static final int MAX_BURN = 3;

    private final List<int[]> fuels = new ArrayList<>();
    private final List<int[]> burns = new ArrayList<>();
    private final List<Integer> takeoffs = new ArrayList<>();
    private int landingTotal, takeoffTotal;

    /** 총 비행기 수 기준: 착륙+이륙이 totalPlanes가 될 때까지 도착 */
    public ArrivalPlan(long seed, int totalPlanes, int maxPerStep) {
        this(seed, totalPlanes, Integer.MAX_VALUE, maxPerStep);
    }

    /** 시간 기준: 1~steps 시간 동안 매 시간 0~maxPerStep대씩 도착 (과제 시뮬레이션용) */
    public static ArrivalPlan forSteps(long seed, int steps, int maxPerStep) {
        return new ArrivalPlan(seed, Integer.MAX_VALUE, steps, maxPerStep);
    }

    private ArrivalPlan(long seed, int totalPlanes, int maxSteps, int maxPerStep) {
        Random r = new Random(seed);
        int remaining = totalPlanes;
        while (remaining > 0 && fuels.size() < maxSteps) {
            int nl = Math.min(r.nextInt(maxPerStep + 1), remaining);
            remaining -= nl;
            int nt = Math.min(r.nextInt(maxPerStep + 1), remaining);
            remaining -= nt;

            int[] f = new int[nl], b = new int[nl];
            for (int i = 0; i < nl; i++) {
                b[i] = 1 + r.nextInt(MAX_BURN);
                f[i] = b[i] + r.nextInt(MAX_FUEL - b[i] + 1);
            }
            fuels.add(f);
            burns.add(b);
            takeoffs.add(nt);
            landingTotal += nl;
            takeoffTotal += nt;
        }
    }

    /** 마지막 도착 시간 (1부터) */
    public int lastTime()     { return fuels.size(); }
    public int landingTotal() { return landingTotal; }
    public int takeoffTotal() { return takeoffTotal; }

    @Override public int[] landingFuels(int t) {
        return t >= 1 && t <= fuels.size() ? fuels.get(t - 1).clone() : new int[0];
    }
    @Override public int[] landingBurnRates(int t) {
        return t >= 1 && t <= burns.size() ? burns.get(t - 1).clone() : new int[0];
    }
    @Override public int takeoffCount(int t) {
        return t >= 1 && t <= takeoffs.size() ? takeoffs.get(t - 1) : 0;
    }
}
