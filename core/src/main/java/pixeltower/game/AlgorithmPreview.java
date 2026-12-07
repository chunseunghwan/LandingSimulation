package pixeltower.game;

/**
 * 업그레이드 화면의 알고리즘 카드용 비교 수치: 같은 근무(시드 3개)를 긴급만 처리하는 플레이어로 돌려
 * 자동 관제 알고리즘별 평균 긴급 수를 센다 (설계 §5.3 "시뮬레이션 비교 수치").
 */
public final class AlgorithmPreview {
    private AlgorithmPreview() {}

    private static double[] cache;
    private static int cachedTier;

    /** [Baseline, LRU, 연료 우선] 평균 긴급 수 */
    public static synchronized double[] emergencies(int tier) {
        if (cache != null && cachedTier == tier) return cache;
        double[] out = new double[3];
        for (int a = 1; a <= 3; a++) {
            for (long seed = 1; seed <= 3; seed++) {
                Loadout l = Loadout.base();
                l.tier = tier;
                l.algorithm = a;
                Shift s = new Shift(GameRules.base(), l, seed, java.util.List.of());
                while (!s.over()) {
                    for (EmergencyCard c : s.cards()) {
                        if (c.reservedRunway() >= 0) continue;
                        for (int r = s.airport().runways().size() - 1; r >= 0; r--)
                            if (s.assign(c.plane().id(), r) == AssignResult.OK) break;
                    }
                    s.step();
                }
                out[a - 1] += s.emergenciesHandled() / 3.0;
            }
        }
        cachedTier = tier;
        return cache = out;
    }
}
