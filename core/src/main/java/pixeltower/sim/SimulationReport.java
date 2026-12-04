package pixeltower.sim;

import pixeltower.model.*;
import pixeltower.policy.*;

import java.io.PrintStream;
import java.util.*;
import java.util.function.Supplier;

/**
 * 과제 형식 출력:
 *  - 매 단위 시간마다 일어난 일
 *  - 주기적으로 (a) 각 큐의 내용 (b) 평균 이륙 대기 (c) 평균 착륙 대기 (d) 착륙 시 남은 제한시간 평균
 *  - 완료 후 (a) 긴급 착륙 수·비율 (b) 사고 수·비율
 *
 * 콘솔(Simulate)과 게임의 시뮬레이션 모드(ReportScreen)가 같은 출력을 쓴다.
 * 도착은 1~steps 시간 동안만 일어나고, 그 뒤에는 큐에 남은 비행기를 모두 처리할 때까지 진행한다
 * (모든 비행기가 착륙·이륙·사고 중 하나로 끝나야 비율이 의미 있으므로).
 */
public final class SimulationReport {
    private SimulationReport() {}

    public static final class Options {
        public long seed = 1;
        public int steps = 100;          // 도착이 일어나는 시간 수
        public int interval = 10;        // 주기적 출력 간격
        public int maxPerStep = 3;       // 시간당 최대 도착 (명세: 3)
        public boolean drain = true;     // 도착 종료 후 남은 비행기 처리

        public Options() {}
        public Options(long seed, int steps, int interval, int maxPerStep) {
            this.seed = seed; this.steps = steps; this.interval = interval; this.maxPerStep = maxPerStep;
        }
    }

    static final int DRAIN_CAP = 100_000;   // 안전장치

    /** 한 알고리즘으로 실행하며 과제 형식으로 출력 */
    public static Statistics run(Options o, SchedulingPolicy policy, PrintStream out) {
        ArrivalPlan plan = ArrivalPlan.forSteps(o.seed, o.steps, o.maxPerStep);
        AirPort ap = new AirPort(plan, policy);

        out.println("================ 공항 이착륙 시뮬레이션 ================");
        out.printf("알고리즘: %s | 시뮬레이션 시간: 1~%d%n", policy.name(), o.steps);
        printConditions(o, out);
        out.println("표기: #짝수(남은 제한시간) = 착륙기, #홀수 = 이륙기");

        boolean drainNoticePrinted = false;
        while (true) {
            boolean arriving = ap.getNow() < plan.lastTime();
            if (!arriving && (!o.drain || ap.isIdle())) break;
            if (ap.getNow() >= plan.lastTime() + DRAIN_CAP) {
                out.println("!! 안전 한도 도달, 중단");
                break;
            }
            if (!arriving && !drainNoticePrinted) {
                out.printf("%n######## 도착 종료 (t=%d) → 큐에 남은 비행기 처리 ########%n", plan.lastTime());
                drainNoticePrinted = true;
            }

            ap.step();
            int t = ap.getNow();
            out.printf("%n---------- t=%d ----------%n", t);
            List<String> log = ap.getLog();
            if (log.isEmpty()) out.println("  (도착·이착륙 없음)");
            boolean anyRunway = false;
            for (String line : log) {
                out.println("  " + line);
                if (line.startsWith("R") || line.startsWith("사고")) anyRunway = true;
            }
            if (!log.isEmpty() && !anyRunway) out.println("  (이번 시간 이착륙 없음)");

            if (o.interval > 0 && t % o.interval == 0) printPeriodic(ap, out);
        }

        if (o.interval <= 0 || ap.getNow() % o.interval != 0) printPeriodic(ap, out);
        printFinal(ap, plan, out);
        return ap.getStats();
    }

    /** 과제 조건 요약 */
    private static void printConditions(Options o, PrintStream out) {
        out.println("과제 조건: 활주로 3개 (R1·R2 이착륙, R3 이륙 전용·긴급 착륙 가능), 착륙 큐 4개, 이륙 큐 3개");
        out.printf("          매 단위 시간 착륙기 0~%d대, 이륙기 0~%d대 도착 / 제한 시간 0 → 긴급 착륙 (시간당 최대 3대)%n",
                o.maxPerStep, o.maxPerStep);
    }

    private static void printPeriodic(AirPort ap, PrintStream out) {
        Statistics s = ap.getStats();
        out.printf("  ===== [t=%d 주기 출력] =====%n", ap.getNow());
        out.println("  (a) 각 큐의 내용");
        for (String q : ap.queueLines()) out.println("      " + q);
        out.printf("  (b) 평균 이륙 대기 시간      : %.2f (이륙 %d대)%n", s.avgTakeoffWait(), s.getTakeoffs());
        out.printf("  (c) 평균 착륙 대기 시간      : %.2f (착륙 %d대)%n", s.avgLandingWait(), s.getLands());
        out.printf("  (d) 착륙 시 남은 제한시간 평균: %.2f%n", s.avgRemainLimit());
    }

    private static void printFinal(AirPort ap, ArrivalPlan plan, PrintStream out) {
        Statistics s = ap.getStats();
        out.println();
        out.println("================ 시뮬레이션 완료 ================");
        out.printf("종료 시간: t=%d (도착은 t=%d까지)%n", ap.getNow(), plan.lastTime());
        out.printf("착륙기 도착 %d대 → 착륙 %d대 (일반 %d, 긴급 %d), 사고 %d대, 대기 중 %d대%n",
                s.getArrivals(), s.getLands(), s.getLands() - s.getEmergencies(), s.getEmergencies(),
                s.getCrashes(), ap.waitingLandings());
        out.printf("이륙기 도착 %d대 → 이륙 %d대, 대기 중 %d대%n",
                plan.takeoffTotal(), s.getTakeoffs(), ap.waitingTakeoffs());
        out.printf("(a) 긴급 착륙한 비행기: %d대, 비율 %.2f%% (착륙기 도착 대비)%n", s.getEmergencies(), s.emergencyRate());
        out.printf("(b) 사고 비행기       : %d대, 비율 %.2f%% (착륙기 도착 대비)%n", s.getCrashes(), s.crashRate());
        out.printf("최대 큐 길이: 착륙 큐 %d, 이륙 큐 %d%n", s.getMaxLandingQueue(), s.getMaxTakeoffQueue());
    }

    /** 비교표 지표 하나: 이름과 통계에서 값 꺼내는 방법 */
    public record Metric(String label, java.util.function.ToDoubleFunction<Statistics> f) {
        public double value(Statistics s) { return f.applyAsDouble(s); }
    }

    /** 비교표·CSV·실시간 비교 결과가 함께 쓰는 9개 지표 */
    public static final List<Metric> METRICS = List.of(
            new Metric("평균 이륙 대기 시간", Statistics::avgTakeoffWait),
            new Metric("평균 착륙 대기 시간", Statistics::avgLandingWait),
            new Metric("착륙 시 평균 잔여 제한시간", Statistics::avgRemainLimit),
            new Metric("긴급 착륙 수", s -> s.getEmergencies()),
            new Metric("긴급 착륙 비율(%)", Statistics::emergencyRate),
            new Metric("사고 수", s -> s.getCrashes()),
            new Metric("사고 비율(%)", Statistics::crashRate),
            new Metric("최대 착륙 큐 길이", s -> s.getMaxLandingQueue()),
            new Metric("최대 이륙 큐 길이", s -> s.getMaxTakeoffQueue()));

    /** 같은 도착으로 Baseline과 LRU를 조용히 실행한 통계 (키: 알고리즘 이름, 순서 유지) */
    public static Map<String, Statistics> compareStats(Options o) {
        List<Supplier<SchedulingPolicy>> policies = List.of(BaselinePolicy::new, LruPolicy::new);
        Map<String, Statistics> result = new LinkedHashMap<>();
        PrintStream silent = new PrintStream(PrintStream.nullOutputStream());
        for (Supplier<SchedulingPolicy> p : policies) {
            SchedulingPolicy policy = p.get();
            result.put(policy.name(), run(o, policy, silent));
        }
        return result;
    }

    /** 같은 도착으로 Baseline과 LRU를 조용히 실행해 비교표 출력 */
    public static void compare(Options o, PrintStream out) {
        printCompareTable(o, compareStats(o), out);
    }

    /** 이미 계산된 비교 통계로 비교표 출력 */
    public static void printCompareTable(Options o, Map<String, Statistics> m, PrintStream out) {
        List<String> names = new ArrayList<>(m.keySet());
        List<Statistics> stats = new ArrayList<>(m.values());
        out.println("================ 알고리즘 비교: Baseline vs LRU ================");
        out.printf("시뮬레이션 시간: 1~%d | 두 알고리즘에 같은 도착 비행기를 입력%n", o.steps);
        printConditions(o, out);
        out.println();
        out.printf("%s %12s %12s %s%n", pad("지표", LABEL_WIDTH), names.get(0), names.get(1), " ".repeat(8) + "차이");
        for (Metric metric : METRICS) {
            double a = metric.value(stats.get(0)), b = metric.value(stats.get(1));
            out.printf("%s %12.2f %12.2f %+12.2f%n", pad(metric.label(), LABEL_WIDTH), a, b, b - a);
        }
    }

    private static final int LABEL_WIDTH = 28;

    /** 고정폭 글꼴에서 한글은 두 칸을 차지하므로 화면 폭 기준으로 공백을 채운다 */
    public static String pad(String s, int width) {
        int w = 0;
        for (char c : s.toCharArray()) w += (c >= 0x1100 && Character.UnicodeScript.of(c) == Character.UnicodeScript.HANGUL) ? 2 : 1;
        return s + " ".repeat(Math.max(0, width - w));
    }
}
