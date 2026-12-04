package landing;

import java.util.*;

/**
 * 정책 분리 / 도착 계획 / LRU 동작 검증 (JUnit 없이 main으로 실행).
 */
public class PolicyTest {
    static int pass = 0, fail = 0;

    static void check(String name, boolean ok) {
        if (ok) pass++; else fail++;
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + name);
    }

    /** 도착이 끝나고 큐가 빌 때까지 실행 */
    static AirPort runToEnd(ArrivalPlan plan, SchedulingPolicy policy) {
        AirPort ap = new AirPort(plan, policy);
        int cap = plan.lastTime() + 100_000;
        while (ap.getNow() < cap && (ap.getNow() < plan.lastTime() || !ap.isIdle())) ap.step();
        return ap;
    }

    public static void main(String[] args) {
        // 1. 도착 계획: 비행기 수, 재현성, 수치 범위
        for (int n : new int[]{10, 100, 1000}) {
            ArrivalPlan a = new ArrivalPlan(42, n, 3), b = new ArrivalPlan(42, n, 3);
            check("N=" + n + " 총 비행기 수", a.landingTotal() + a.takeoffTotal() == n);
            boolean same = a.lastTime() == b.lastTime();
            for (int t = 1; same && t <= a.lastTime(); t++)
                same = Arrays.equals(a.landingFuels(t), b.landingFuels(t))
                        && Arrays.equals(a.landingBurnRates(t), b.landingBurnRates(t))
                        && a.takeoffCount(t) == b.takeoffCount(t);
            check("N=" + n + " 같은 시드 → 같은 도착 시퀀스", same);

            boolean range = true, perStep = true;
            for (int t = 1; t <= a.lastTime(); t++) {
                int[] f = a.landingFuels(t), r = a.landingBurnRates(t);
                perStep &= f.length <= 3 && a.takeoffCount(t) <= 3;
                for (int i = 0; i < f.length; i++)
                    range &= r[i] >= 1 && r[i] <= ArrivalPlan.MAX_BURN
                            && f[i] <= ArrivalPlan.MAX_FUEL && f[i] / r[i] >= 1;
            }
            check("N=" + n + " 연료·소모량 범위, 초기 제한시간 ≥ 1", range);
            check("N=" + n + " 시간당 도착 0~3대", perStep);
        }
        check("다른 시드 → 다른 시퀀스",
                !Arrays.equals(new ArrivalPlan(1, 100, 3).landingFuels(1), new ArrivalPlan(2, 100, 3).landingFuels(1))
                        || new ArrivalPlan(1, 100, 3).lastTime() != new ArrivalPlan(2, 100, 3).lastTime());

        // 2. 두 정책 모두: 보존 법칙, 큐 비움, 결정성
        for (int n : new int[]{10, 100, 1000}) {
            ArrivalPlan plan = new ArrivalPlan(7, n, 3);
            for (SchedulingPolicy pol : new SchedulingPolicy[]{new BaselinePolicy(), new LruPolicy()}) {
                String tag = pol.name() + " N=" + n;
                AirPort ap = runToEnd(plan, pol);
                Statistics s = ap.getStats();
                check(tag + " 큐 모두 비움", ap.isIdle());
                check(tag + " 착륙+사고 = 도착 착륙기", s.getLands() + s.getCrashes() == plan.landingTotal());
                check(tag + " 이륙 = 도착 이륙기", s.getTakeoffs() == plan.takeoffTotal());
                check(tag + " 최대 큐 길이 기록", n < 10 || s.getMaxLandingQueue() + s.getMaxTakeoffQueue() > 0);
            }
            Statistics s1 = runToEnd(plan, new LruPolicy()).getStats();
            Statistics s2 = runToEnd(plan, new LruPolicy()).getStats();
            check("N=" + n + " 같은 입력 두 번 → 같은 결과",
                    s1.avgLandingWait() == s2.avgLandingWait() && s1.avgTakeoffWait() == s2.avgTakeoffWait()
                            && s1.getCrashes() == s2.getCrashes());
        }

        // 3. LRU tie-break: 크기가 같으면 가장 오래 배정받지 않은 큐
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
            check("LRU 배정: 동률이면 순환 0,1,2,3,0,1,2,3 " + picked, picked.equals(List.of(0, 1, 2, 3, 0, 1, 2, 3)));

            BaselinePolicy base = new BaselinePolicy();
            qs.forEach(ArrayDeque::clear);
            check("Baseline 배정: 동률이면 항상 첫 큐", qs.indexOf(base.chooseLandingQueue(qs)) == 0
                    && qs.indexOf(base.chooseLandingQueue(qs)) == 0);
        }

        // 4. LRU 큐 선택: 같은 활주로 착륙 큐 2개를 번갈아 서비스
        {
            Runway r = new Runway(1, true);
            for (int i = 0; i < 3; i++) {
                r.landingQueue.get(0).offer(AirPlane.landing(0, 50, 1));
                r.landingQueue.get(1).offer(AirPlane.landing(0, 50, 1));
            }
            LruPolicy lru = new LruPolicy();
            List<Integer> from = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                int a = r.landingQueue.get(0).size();
                lru.serve(r);
                from.add(r.landingQueue.get(0).size() < a ? 0 : 1);
            }
            check("LRU 서비스: 착륙 큐 번갈아 " + from, from.equals(List.of(0, 1, 0, 1)));
        }

        // 5. 긴급도 우선: LRU 차례여도 임계값 이하 선두가 먼저
        {
            Runway r = new Runway(1, true);
            r.landingQueue.get(0).offer(AirPlane.landing(0, 50, 1));
            r.landingQueue.get(1).offer(AirPlane.landing(0, 50, 1));
            LruPolicy lru = new LruPolicy();
            lru.serve(r);                                          // 큐0 서비스 → 다음 LRU 차례는 큐1
            r.landingQueue.get(0).offer(AirPlane.landing(0, 2, 1)); // 큐0에 급한 비행기
            r.landingQueue.get(1).poll();
            r.landingQueue.get(1).offer(AirPlane.landing(0, 50, 1));
            AirPlane p = lru.serve(r);
            check("LRU도 임계값(THRESHOLD) 이하 선두를 먼저 착륙", p != null && p.limitTime == 2);
        }

        // 6. 긴급착륙 활주로 순서
        {
            Runway[] rw = {new Runway(1, true), new Runway(2, true), new Runway(3, false)};
            BaselinePolicy base = new BaselinePolicy();
            check("Baseline 긴급 1대 → R3", Arrays.equals(base.emergencyOrder(rw, 1), new int[]{2}));
            check("Baseline 긴급 5대 → R3,R1,R2 (최대 3)", Arrays.equals(base.emergencyOrder(rw, 5), new int[]{2, 0, 1}));

            LruPolicy lru = new LruPolicy();
            check("LRU 긴급 1대 → R3", Arrays.equals(lru.emergencyOrder(rw, 1), new int[]{2}));
            lru.onRunwayUsed(rw[0]);                                // R1을 최근에 사용
            check("LRU 긴급 2대 → R3, 오래 안 쓴 R2", Arrays.equals(lru.emergencyOrder(rw, 2), new int[]{2, 1}));
            lru.onRunwayUsed(rw[1]);                                // 이제 R1이 더 오래됨
            check("LRU 긴급 3대 → R3, R1, R2", Arrays.equals(lru.emergencyOrder(rw, 3), new int[]{2, 0, 1}));
        }

        // 7. id가 실행마다 초기화됨 (두 정책이 같은 id를 받음)
        {
            ArrivalPlan plan = new ArrivalPlan(3, 10, 3);
            AirPort a = new AirPort(plan, new BaselinePolicy());
            a.step();
            List<String> la = new ArrayList<>(a.getLog());
            AirPort b = new AirPort(plan, new LruPolicy());
            b.step();
            List<String> arrivalsA = la.stream().filter(s -> s.contains("도착")).toList();
            List<String> arrivalsB = b.getLog().stream().filter(s -> s.contains("도착")).toList();
            check("두 정책의 도착 로그(id 포함) 동일", arrivalsA.equals(arrivalsB));
        }

        // 8. 규칙을 모두 끈 LRU = Baseline (분리 실험의 전제)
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
            check("규칙 모두 끈 LRU = Baseline (0~" + load + "대)", same);
        }
        check("이름: 전체 LRU / 일부 규칙",
                new LruPolicy().name().equals("LRU") && new LruPolicy(true, false, true).name().equals("LRU(배정+긴급)"));

        // 9. 시간 기준 도착 계획
        {
            ArrivalPlan p = ArrivalPlan.forSteps(5, 50, 3), q = ArrivalPlan.forSteps(5, 50, 3);
            check("forSteps: 도착 시간 = 50", p.lastTime() == 50);
            check("forSteps: 같은 시드 → 같은 총 대수",
                    p.landingTotal() == q.landingTotal() && p.takeoffTotal() == q.takeoffTotal());
            check("forSteps: 51시간 이후 도착 없음", p.landingFuels(51).length == 0 && p.takeoffCount(51) == 0);
        }

        // 10. 과제 형식 출력
        {
            var buf = new java.io.ByteArrayOutputStream();
            var out = new java.io.PrintStream(buf, true, java.nio.charset.StandardCharsets.UTF_8);
            SimulationReport.Options o = new SimulationReport.Options(3, 30, 10, 3);
            Statistics s = SimulationReport.run(o, new BaselinePolicy(), out);
            String text = buf.toString(java.nio.charset.StandardCharsets.UTF_8);
            ArrivalPlan plan = ArrivalPlan.forSteps(3, 30, 3);

            boolean everyStep = true;
            for (int t = 1; t <= 30; t++) everyStep &= text.contains("---------- t=" + t + " ----------");
            check("출력: 매 단위 시간 기록 (t=1~30)", everyStep);
            check("출력: 주기 출력 t=10,20,30", text.contains("[t=10 주기 출력]")
                    && text.contains("[t=20 주기 출력]") && text.contains("[t=30 주기 출력]"));
            check("출력: (a) 큐 내용 (b)(c)(d) 평균", text.contains("(a) 각 큐의 내용") && text.contains("R3 이륙큐")
                    && text.contains("(b) 평균 이륙") && text.contains("(c) 평균 착륙") && text.contains("(d) 착륙 시"));
            check("출력: 완료 후 긴급·사고 수와 비율", text.contains("(a) 긴급 착륙한 비행기") && text.contains("(b) 사고 비행기"));
            check("출력: 남은 비행기 모두 처리", s.getLands() + s.getCrashes() == plan.landingTotal()
                    && s.getTakeoffs() == plan.takeoffTotal());

            var buf2 = new java.io.ByteArrayOutputStream();
            SimulationReport.run(o, new BaselinePolicy(),
                    new java.io.PrintStream(buf2, true, java.nio.charset.StandardCharsets.UTF_8));
            check("출력: 같은 옵션 → 같은 텍스트", text.equals(buf2.toString(java.nio.charset.StandardCharsets.UTF_8)));

            var buf3 = new java.io.ByteArrayOutputStream();
            SimulationReport.compare(o, new java.io.PrintStream(buf3, true, java.nio.charset.StandardCharsets.UTF_8));
            String cmp = buf3.toString(java.nio.charset.StandardCharsets.UTF_8);
            check("비교표: 두 정책 이름과 지표", cmp.contains("Baseline") && cmp.contains("LRU") && cmp.contains("사고 비율"));
        }

        System.out.printf("%n결과: %d 통과, %d 실패%n", pass, fail);
        if (fail > 0) System.exit(1);
    }
}
