package pixeltower.policy;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import pixeltower.model.*;
import pixeltower.sim.SimulationReport;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * 정책 분리 / 도착 계획 / LRU 동작 검증.
 * 기존 main 기반 PolicyTest의 check(...) 63개를 같은 이름의 동적 테스트로 옮겼다 (검사 하나 = 테스트 하나).
 */
class PolicyTest {

    /** 기존 check(이름, 결과)와 같은 모양: 이름을 가진 테스트 하나를 목록에 추가 */
    private static void check(List<DynamicTest> out, String name, boolean ok) {
        out.add(dynamicTest(name, () -> assertTrue(ok, name)));
    }

    /** 도착이 끝나고 큐가 빌 때까지 실행 */
    static AirPort runToEnd(ArrivalPlan plan, SchedulingPolicy policy) {
        AirPort ap = new AirPort(plan, policy);
        int cap = plan.lastTime() + 100_000;
        while (ap.getNow() < cap && (ap.getNow() < plan.lastTime() || !ap.isIdle())) ap.step();
        return ap;
    }

    @TestFactory
    List<DynamicTest> arrivalPlan() {
        List<DynamicTest> t = new ArrayList<>();
        for (int n : new int[]{10, 100, 1000}) {
            ArrivalPlan a = new ArrivalPlan(42, n, 3), b = new ArrivalPlan(42, n, 3);
            check(t, "N=" + n + " 총 비행기 수", a.landingTotal() + a.takeoffTotal() == n);
            boolean same = a.lastTime() == b.lastTime();
            for (int s = 1; same && s <= a.lastTime(); s++)
                same = Arrays.equals(a.landingFuels(s), b.landingFuels(s))
                        && Arrays.equals(a.landingBurnRates(s), b.landingBurnRates(s))
                        && a.takeoffCount(s) == b.takeoffCount(s);
            check(t, "N=" + n + " 같은 시드 → 같은 도착 시퀀스", same);

            boolean range = true, perStep = true;
            for (int s = 1; s <= a.lastTime(); s++) {
                int[] f = a.landingFuels(s), r = a.landingBurnRates(s);
                perStep &= f.length <= 3 && a.takeoffCount(s) <= 3;
                for (int i = 0; i < f.length; i++)
                    range &= r[i] >= 1 && r[i] <= ArrivalPlan.MAX_BURN
                            && f[i] <= ArrivalPlan.MAX_FUEL && f[i] / r[i] >= 1;
            }
            check(t, "N=" + n + " 연료·소모량 범위, 초기 제한시간 ≥ 1", range);
            check(t, "N=" + n + " 시간당 도착 0~3대", perStep);
        }
        check(t, "다른 시드 → 다른 시퀀스",
                !Arrays.equals(new ArrivalPlan(1, 100, 3).landingFuels(1), new ArrivalPlan(2, 100, 3).landingFuels(1))
                        || new ArrivalPlan(1, 100, 3).lastTime() != new ArrivalPlan(2, 100, 3).lastTime());
        return t;
    }

    @TestFactory
    List<DynamicTest> conservationAndDeterminism() {
        List<DynamicTest> t = new ArrayList<>();
        for (int n : new int[]{10, 100, 1000}) {
            ArrivalPlan plan = new ArrivalPlan(7, n, 3);
            for (SchedulingPolicy pol : new SchedulingPolicy[]{new BaselinePolicy(), new LruPolicy()}) {
                String tag = pol.name() + " N=" + n;
                AirPort ap = runToEnd(plan, pol);
                Statistics s = ap.getStats();
                check(t, tag + " 큐 모두 비움", ap.isIdle());
                check(t, tag + " 착륙+사고 = 도착 착륙기", s.getLands() + s.getCrashes() == plan.landingTotal());
                check(t, tag + " 이륙 = 도착 이륙기", s.getTakeoffs() == plan.takeoffTotal());
                check(t, tag + " 최대 큐 길이 기록", n < 10 || s.getMaxLandingQueue() + s.getMaxTakeoffQueue() > 0);
            }
            Statistics s1 = runToEnd(plan, new LruPolicy()).getStats();
            Statistics s2 = runToEnd(plan, new LruPolicy()).getStats();
            check(t, "N=" + n + " 같은 입력 두 번 → 같은 결과",
                    s1.avgLandingWait() == s2.avgLandingWait() && s1.avgTakeoffWait() == s2.avgTakeoffWait()
                            && s1.getCrashes() == s2.getCrashes());
        }
        return t;
    }

    @TestFactory
    List<DynamicTest> lruRules() {
        List<DynamicTest> t = new ArrayList<>();

        // LRU tie-break: 크기가 같으면 가장 오래 배정받지 않은 큐
        {
            List<ArrayDeque<AirPlane>> qs = List.of(new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>());
            LruPolicy lru = new LruPolicy();
            List<Integer> picked = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                ArrayDeque<AirPlane> q = lru.chooseLandingQueue(qs);
                picked.add(qs.indexOf(q));
                q.offer(AirPlane.landing(0, 50, 1));
                if (i == 3) qs.forEach(ArrayDeque::clear);   // 모두 비워서 다시 동률
            }
            check(t, "LRU 배정: 동률이면 순환 0,1,2,3,0,1,2,3 " + picked, picked.equals(List.of(0, 1, 2, 3, 0, 1, 2, 3)));

            BaselinePolicy base = new BaselinePolicy();
            qs.forEach(ArrayDeque::clear);
            check(t, "Baseline 배정: 동률이면 항상 첫 큐", qs.indexOf(base.chooseLandingQueue(qs)) == 0
                    && qs.indexOf(base.chooseLandingQueue(qs)) == 0);
        }

        // LRU 큐 선택: 같은 활주로 착륙 큐 2개를 번갈아 서비스
        {
            Runway r = new Runway(1, true);
            for (int i = 0; i < 3; i++) {
                r.landingQueues().get(0).offer(AirPlane.landing(0, 50, 1));
                r.landingQueues().get(1).offer(AirPlane.landing(0, 50, 1));
            }
            LruPolicy lru = new LruPolicy();
            List<Integer> from = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                int a = r.landingQueues().get(0).size();
                lru.serve(r);
                from.add(r.landingQueues().get(0).size() < a ? 0 : 1);
            }
            check(t, "LRU 서비스: 착륙 큐 번갈아 " + from, from.equals(List.of(0, 1, 0, 1)));
        }

        // 긴급도 우선: LRU 차례여도 임계값 이하 선두가 먼저
        {
            Runway r = new Runway(1, true);
            r.landingQueues().get(0).offer(AirPlane.landing(0, 50, 1));
            r.landingQueues().get(1).offer(AirPlane.landing(0, 50, 1));
            LruPolicy lru = new LruPolicy();
            lru.serve(r);                                                 // 큐0 서비스 → 다음 LRU 차례는 큐1
            r.landingQueues().get(0).offer(AirPlane.landing(0, 2, 1));    // 큐0에 급한 비행기
            r.landingQueues().get(1).poll();
            r.landingQueues().get(1).offer(AirPlane.landing(0, 50, 1));
            AirPlane p = lru.serve(r);
            check(t, "LRU도 임계값(THRESHOLD) 이하 선두를 먼저 착륙", p != null && p.limitTime() == 2);
        }
        return t;
    }

    @TestFactory
    List<DynamicTest> emergencyOrder() {
        List<DynamicTest> t = new ArrayList<>();
        List<Runway> rw = List.of(new Runway(1, true), new Runway(2, true), new Runway(3, false));
        BaselinePolicy base = new BaselinePolicy();
        check(t, "Baseline 긴급 1대 → R3", Arrays.equals(base.emergencyOrder(rw, 1), new int[]{2}));
        check(t, "Baseline 긴급 5대 → R3,R1,R2 (최대 3)", Arrays.equals(base.emergencyOrder(rw, 5), new int[]{2, 0, 1}));

        LruPolicy lru = new LruPolicy();
        check(t, "LRU 긴급 1대 → R3", Arrays.equals(lru.emergencyOrder(rw, 1), new int[]{2}));
        lru.onRunwayUsed(rw.get(0));                                // R1을 최근에 사용
        check(t, "LRU 긴급 2대 → R3, 오래 안 쓴 R2", Arrays.equals(lru.emergencyOrder(rw, 2), new int[]{2, 1}));
        lru.onRunwayUsed(rw.get(1));                                // 이제 R1이 더 오래됨
        check(t, "LRU 긴급 3대 → R3, R1, R2", Arrays.equals(lru.emergencyOrder(rw, 3), new int[]{2, 0, 1}));
        return t;
    }

    @TestFactory
    List<DynamicTest> idsAndAblation() {
        List<DynamicTest> t = new ArrayList<>();
        // id가 실행마다 초기화됨 (두 정책이 같은 id를 받음)
        {
            ArrivalPlan plan = new ArrivalPlan(3, 10, 3);
            AirPort a = new AirPort(plan, new BaselinePolicy());
            a.step();
            List<String> la = new ArrayList<>(a.getLog());
            AirPort b = new AirPort(plan, new LruPolicy());
            b.step();
            List<String> arrivalsA = la.stream().filter(s -> s.contains("도착")).toList();
            List<String> arrivalsB = b.getLog().stream().filter(s -> s.contains("도착")).toList();
            check(t, "두 정책의 도착 로그(id 포함) 동일", arrivalsA.equals(arrivalsB));
        }

        // 규칙을 모두 끈 LRU = Baseline (분리 실험의 전제)
        for (int load : new int[]{2, 3}) {
            boolean same = true;
            for (long seed = 1; seed <= 5; seed++) {
                ArrivalPlan plan = new ArrivalPlan(seed, 1000, load);
                Statistics b = runToEnd(plan, new BaselinePolicy()).getStats();
                Statistics o = runToEnd(plan, new LruPolicy(false, false, false)).getStats();
                same &= b.avgTakeoffWait() == o.avgTakeoffWait() && b.avgLandingWait() == o.avgLandingWait()
                        && b.getEmergencies() == o.getEmergencies() && b.getCrashes() == o.getCrashes()
                        && b.getMaxTakeoffQueue() == o.getMaxTakeoffQueue();
            }
            check(t, "규칙 모두 끈 LRU = Baseline (0~" + load + "대)", same);
        }
        check(t, "이름: 전체 LRU / 일부 규칙",
                new LruPolicy().name().equals("LRU") && new LruPolicy(true, false, true).name().equals("LRU(배정+긴급)"));

        // 시간 기준 도착 계획
        {
            ArrivalPlan p = ArrivalPlan.forSteps(5, 50, 3), q = ArrivalPlan.forSteps(5, 50, 3);
            check(t, "forSteps: 도착 시간 = 50", p.lastTime() == 50);
            check(t, "forSteps: 같은 시드 → 같은 총 대수",
                    p.landingTotal() == q.landingTotal() && p.takeoffTotal() == q.takeoffTotal());
            check(t, "forSteps: 51시간 이후 도착 없음", p.landingFuels(51).length == 0 && p.takeoffCount(51) == 0);
        }
        return t;
    }

    private static String capture(java.util.function.Consumer<PrintStream> body) {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        body.accept(new PrintStream(buf, true, StandardCharsets.UTF_8));
        return buf.toString(StandardCharsets.UTF_8);
    }

    @TestFactory
    List<DynamicTest> reportOutput() {
        List<DynamicTest> t = new ArrayList<>();
        SimulationReport.Options o = new SimulationReport.Options(3, 30, 10, 3);
        Statistics[] s = new Statistics[1];
        String text = capture(out -> s[0] = SimulationReport.run(o, new BaselinePolicy(), out));
        ArrivalPlan plan = ArrivalPlan.forSteps(3, 30, 3);

        boolean everyStep = true;
        for (int i = 1; i <= 30; i++) everyStep &= text.contains("---------- t=" + i + " ----------");
        check(t, "출력: 매 단위 시간 기록 (t=1~30)", everyStep);
        check(t, "출력: 주기 출력 t=10,20,30", text.contains("[t=10 주기 출력]")
                && text.contains("[t=20 주기 출력]") && text.contains("[t=30 주기 출력]"));
        check(t, "출력: (a) 큐 내용 (b)(c)(d) 평균", text.contains("(a) 각 큐의 내용") && text.contains("R3 이륙큐")
                && text.contains("(b) 평균 이륙") && text.contains("(c) 평균 착륙") && text.contains("(d) 착륙 시"));
        check(t, "출력: 완료 후 긴급·사고 수와 비율", text.contains("(a) 긴급 착륙한 비행기") && text.contains("(b) 사고 비행기"));
        check(t, "출력: 남은 비행기 모두 처리", s[0].getLands() + s[0].getCrashes() == plan.landingTotal()
                && s[0].getTakeoffs() == plan.takeoffTotal());

        String again = capture(out -> SimulationReport.run(o, new BaselinePolicy(), out));
        check(t, "출력: 같은 옵션 → 같은 텍스트", text.equals(again));

        String cmp = capture(out -> SimulationReport.compare(o, out));
        check(t, "비교표: 두 정책 이름과 지표", cmp.contains("Baseline") && cmp.contains("LRU") && cmp.contains("사고 비율"));
        return t;
    }
}
