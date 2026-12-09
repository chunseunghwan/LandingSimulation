package pixeltower.sim;

import pixeltower.model.*;
import pixeltower.policy.*;

import java.util.*;
import java.util.function.Supplier;

/**
 * Baseline vs LRU 비교.
 * 비행기 수(SIZES)별로 시드 여러 개로 같은 도착 계획을 만들어 두 정책에 똑같이 넣고,
 * 도착이 끝나고 큐가 빌 때까지 실행한 뒤 지표의 평균 ± 표준편차를 비교표로 출력한다.
 *
 * 사용법: java Compare [시드 수=30] [시간당 최대 도착=명세 3과 저부하 2 둘 다]
 */
public class Compare {
    static final int[] SIZES = {10, 100, 1000, 2000, 3000};

    static final String[] METRICS = {
            "평균 이륙 대기 시간", "평균 착륙 대기 시간", "착륙 시 평균 잔여 제한 시간",
            "긴급 착륙 수", "긴급 착륙 비율(%)", "사고 수", "사고 비율(%)",
            "최대 착륙 큐 길이", "최대 이륙 큐 길이", "종료까지 걸린 시간"
    };

    public static void main(String[] args) {
        int seeds = args.length > 0 ? Integer.parseInt(args[0]) : 30;
        int[] loads = args.length > 1 ? new int[]{Integer.parseInt(args[1])} : new int[]{3, 2};

        for (int load : loads) {
            System.out.printf("%n######## 시간당 도착 0~%d대 (%s) / 시드 %d개 평균 ± 표준편차 ########%n",
                    load, load == 3 ? "명세 조건" : "저부하 조건", seeds);
            for (int n : SIZES) {
                double[][] base = new double[seeds][], lru = new double[seeds][];
                for (int s = 0; s < seeds; s++) {
                    ArrivalPlan plan = new ArrivalPlan(s + 1, n, load);
                    base[s] = run(plan, BaselinePolicy::new);
                    lru[s] = run(plan, LruPolicy::new);
                }
                printTable(n, base, lru);
            }
        }
    }

    /** 도착이 끝나고 큐가 빌 때까지 실행하고 지표를 반환 */
    static double[] run(ArrivalPlan plan, Supplier<SchedulingPolicy> policy) {
        AirPort ap = new AirPort(plan, policy.get());
        int cap = plan.lastTime() + 100_000;   // 안전장치
        while (ap.getNow() < cap && (ap.getNow() < plan.lastTime() || !ap.isIdle())) ap.step();
        Statistics s = ap.getStats();
        return new double[]{
                s.avgTakeoffWait(), s.avgLandingWait(), s.avgRemainLimit(),
                s.getEmergencies(), s.emergencyRate(), s.getCrashes(), s.crashRate(),
                s.getMaxLandingQueue(), s.getMaxTakeoffQueue(), ap.getNow()
        };
    }

    static void printTable(int n, double[][] base, double[][] lru) {
        System.out.printf("%n=== 비행기 %d대 ===%n", n);
        System.out.println("| 지표 | Baseline | LRU | 차이(LRU-Base, 같은 시드끼리) | LRU가 작음/같음/큼 |");
        System.out.println("|---|---|---|---|---|");
        for (int m = 0; m < METRICS.length; m++) {
            double[] b = column(base, m), l = column(lru, m), d = new double[b.length];
            int lower = 0, equal = 0;
            for (int i = 0; i < d.length; i++) {
                d[i] = l[i] - b[i];
                if (d[i] < -1e-9) lower++; else if (d[i] <= 1e-9) equal++;
            }
            System.out.printf("| %s | %.2f ± %.2f | %.2f ± %.2f | %+.2f ± %.2f | %d/%d/%d |%n",
                    METRICS[m], mean(b), sd(b), mean(l), sd(l), mean(d), sd(d),
                    lower, equal, d.length - lower - equal);
        }
    }

    static double[] column(double[][] rows, int m) {
        double[] c = new double[rows.length];
        for (int i = 0; i < rows.length; i++) c[i] = rows[i][m];
        return c;
    }

    static double mean(double[] x) {
        return Arrays.stream(x).average().orElse(0);
    }

    static double sd(double[] x) {
        if (x.length < 2) return 0;
        double mu = mean(x), ss = 0;
        for (double v : x) ss += (v - mu) * (v - mu);
        return Math.sqrt(ss / (x.length - 1));
    }
}
