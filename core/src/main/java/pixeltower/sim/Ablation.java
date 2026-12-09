package pixeltower.sim;

import pixeltower.model.*;
import pixeltower.policy.*;

import java.util.*;
import java.util.function.Supplier;

/**
 * LRU 규칙 분리 실험: 세 규칙(배정 tie-break / 착륙 큐 선택 / 긴급 활주로 순서)을
 * 하나만 켠 버전, 하나만 끈 버전, 전부 켠 버전을 Baseline과 같은 시드로 비교한다.
 *
 * 표의 값 = (변형 - Baseline)을 시드마다 구한 평균, 괄호 = 30개 시드 중 Baseline보다 작음/큼 횟수.
 * 대기·긴급·사고는 모두 작을수록 좋다.
 *
 * 사용법: java Ablation [시드 수=30]
 */
public class Ablation {
    static final int[] SIZES = {10,100,1000, 2000,3000};
    static final int[] LOADS = {3, 2};

    static final String[] METRICS = {"이륙 대기", "착륙 대기", "긴급 착륙 수", "사고 수", "최대 이륙 큐"};

    static final List<Supplier<SchedulingPolicy>> VARIANTS = List.of(
            () -> new LruPolicy(true, false, false),    // 하나만 켬
            () -> new LruPolicy(false, true, false),
            () -> new LruPolicy(false, false, true),
            () -> new LruPolicy(false, true, true),     // 하나만 끔
            () -> new LruPolicy(true, false, true),
            () -> new LruPolicy(true, true, false),
            () -> new LruPolicy(true, true, true)       // 전부
    );

    public static void main(String[] args) {
        int seeds = args.length > 0 ? Integer.parseInt(args[0]) : 30;
        for (int load : LOADS) {
            System.out.printf("%n######## 시간당 도착 0~%d대 (%s) / 시드 %d개 ########%n",
                    load, load == 3 ? "명세 조건" : "저부하 조건", seeds);
            for (int n : SIZES) {
                double[][] base = new double[seeds][];
                double[][][] var = new double[VARIANTS.size()][seeds][];
                for (int s = 0; s < seeds; s++) {
                    ArrivalPlan plan = new ArrivalPlan(s + 1, n, load);
                    base[s] = run(plan, new BaselinePolicy());
                    for (int v = 0; v < VARIANTS.size(); v++) var[v][s] = run(plan, VARIANTS.get(v).get());
                }
                printTable(n, base, var);
            }
        }
    }

    static double[] run(ArrivalPlan plan, SchedulingPolicy policy) {
        AirPort ap = new AirPort(plan, policy);
        int cap = plan.lastTime() + 100_000;
        while (ap.getNow() < cap && (ap.getNow() < plan.lastTime() || !ap.isIdle())) ap.step();
        Statistics s = ap.getStats();
        return new double[]{s.avgTakeoffWait(), s.avgLandingWait(), s.getEmergencies(), s.getCrashes(),
                s.getMaxTakeoffQueue()};
    }

    static void printTable(int n, double[][] base, double[][][] var) {
        System.out.printf("%n=== 비행기 %d대 ===%n", n);
        StringBuilder head = new StringBuilder("| 정책 |"), line = new StringBuilder("|---|");
        for (String m : METRICS) { head.append(' ').append(m).append(" |"); line.append("---|"); }
        System.out.println(head);
        System.out.println(line);

        StringBuilder b = new StringBuilder("| Baseline (절대값) |");
        for (int m = 0; m < METRICS.length; m++) {
            double sum = 0;
            for (double[] row : base) sum += row[m];
            b.append(String.format(" %.2f |", sum / base.length));
        }
        System.out.println(b);

        for (int v = 0; v < var.length; v++) {
            StringBuilder r = new StringBuilder("| " + VARIANTS.get(v).get().name() + " |");
            for (int m = 0; m < METRICS.length; m++) {
                double sum = 0;
                int lower = 0, higher = 0;
                for (int s = 0; s < base.length; s++) {
                    double d = var[v][s][m] - base[s][m];
                    sum += d;
                    if (d < -1e-9) lower++; else if (d > 1e-9) higher++;
                }
                r.append(String.format(" %+.2f (%d/%d) |", sum / base.length, lower, higher));
            }
            System.out.println(r);
        }
    }
}
