package pixeltower.tower;

/**
 * 구간별 계단식 비용: soft 레벨까지는 early배씩(싸게), 그 뒤로는 late배씩(가파르게).
 * 비용 = 기본값 × early^min(N, soft) × late^max(0, N − soft)
 */
public final class Curve {
    private Curve() {}

    public static double cost(double base, int level, double early, double late, int soft) {
        int n = Math.max(0, level);
        return base * Math.pow(early, Math.min(n, soft)) * Math.pow(late, Math.max(0, n - soft));
    }
}
