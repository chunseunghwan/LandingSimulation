package pixeltower.model;

import pixeltower.policy.*;

import java.util.*;


public class AirPort {
    private final List<Runway> runways = new ArrayList<>();
    private final List<Runway> runwaysView = Collections.unmodifiableList(runways);
    private final Statistics stats = new Statistics();
    private final List<String> log = new ArrayList<>(); // 이번 시간에 일어난 일
    private final Arrivals arrivals;
    private final SchedulingPolicy policy;
    private final EmergencyHandler emergencyHandler;
    private final AirPlane.Ids ids = new AirPlane.Ids();   // 실행(공항)마다 id를 처음부터 → 정책끼리 같은 id
    private int now = 0;

    /** 도착 데이터 공급자: 무작위, 미리 생성된 계획(ArrivalPlan), 하드코딩 시나리오 */
    public interface Arrivals {
        int[] landingFuels(int t);   // t시간에 도착하는 착륙기들의 연료
        int takeoffCount(int t);     // t시간에 도착하는 이륙기 수
        /** 착륙기들의 단위 시간당 연료 소모량 (기본 1) */
        default int[] landingBurnRates(int t) {
            int[] r = new int[landingFuels(t).length];
            Arrays.fill(r, 1);
            return r;
        }
    }

    /** 무작위 도착 (과제 조건: 각 0~3대), 시드 지정 가능 */
    public static class RandomArrivals implements Arrivals {
        private final Random rand;
        public RandomArrivals()          { this.rand = new Random(); }
        public RandomArrivals(long seed) { this.rand = new Random(seed); }
        public int[] landingFuels(int t) {
            int n = rand.nextInt(4);
            int[] f = new int[n];
            for (int i = 0; i < n; i++) f[i] = rand.nextInt(100) + 1;
            return f;
        }
        public int takeoffCount(int t) { return rand.nextInt(4); }
    }

    public AirPort()                                         { this(new RandomArrivals()); }
    public AirPort(Arrivals arrivals)                        { this(arrivals, new BaselinePolicy()); }
    public AirPort(Arrivals arrivals, SchedulingPolicy policy) {
        this(arrivals, policy, AirportConfig.assignment(), new AutoEmergencyHandler());
    }
    public AirPort(Arrivals arrivals, SchedulingPolicy policy, AirportConfig config, EmergencyHandler emergencyHandler) {
        this.arrivals = arrivals;
        this.policy = policy;
        this.emergencyHandler = emergencyHandler;
        for (int i = 0; i < config.runways().size(); i++) runways.add(new Runway(i + 1, config.runways().get(i)));
    }

    /** 한 시간 단위 진행 */
    public void step() {
        now++;
        log.clear();
        for (Runway r : runways) r.reset();

        updateLimitTime();   // 1. 대기 중인 착륙기 제한 시간 감소
        arrive();            // 2. 새 비행기 도착 (방금 온 비행기는 이번 시간에 감소 안 함)
        recordQueues();      //    최대 큐 길이 기록
        handleEmergency();   // 3. 제한 시간 0인 비행기 긴급착륙 또는 사고
        serveRunways();      // 4. 남은 활주로 일반 이착륙
    }

    private void updateLimitTime() {
        for (ArrayDeque<AirPlane> q : landingQueues())
            for (AirPlane p : q) p.tick();
    }

    private void arrive() {
        int[] fuels = arrivals.landingFuels(now);
        int[] burns = arrivals.landingBurnRates(now);
        for (int i = 0; i < fuels.length; i++) {
            AirPlane p = AirPlane.landing(ids, now, fuels[i], burns[i]);
            policy.chooseLandingQueue(landingQueues()).offer(p);
            stats.recordArrival();
            log.add("착륙 대기 도착 #" + p.id + "(limit=" + p.limitTime + ")");
        }
        int m = arrivals.takeoffCount(now);
        for (int i = 0; i < m; i++) {
            AirPlane p = AirPlane.takeoff(ids, now);
            policy.chooseTakeoffQueue(takeoffQueues()).offer(p);
            log.add("이륙 대기 도착 #" + p.id);
        }
    }

    private List<ArrayDeque<AirPlane>> landingQueues() {
        List<ArrayDeque<AirPlane>> qs = new ArrayList<>();
        for (Runway r : runways) qs.addAll(r.landingQueue);
        return qs;
    }

    private List<ArrayDeque<AirPlane>> takeoffQueues() {
        List<ArrayDeque<AirPlane>> qs = new ArrayList<>();
        for (Runway r : runways) if (r.hasTakeoffQueue) qs.add(r.takeoffQueue);
        return qs;
    }

    private void recordQueues() {
        int l = 0, t = 0;
        for (ArrayDeque<AirPlane> q : landingQueues()) l = Math.max(l, q.size());
        for (ArrayDeque<AirPlane> q : takeoffQueues()) t = Math.max(t, q.size());
        stats.recordQueueLengths(l, t);
    }

    private void handleEmergency() {
        List<AirPlane> emergencies = new ArrayList<>();
        for (ArrayDeque<AirPlane> q : landingQueues()) {
            Iterator<AirPlane> it = q.iterator();
            while (it.hasNext()) {
                AirPlane p = it.next();
                if (p.limitTime == 0) { emergencies.add(p); it.remove(); }
            }
        }

        if (emergencies.isEmpty()) return;
        emergencyHandler.handle(emergencies, runwaysView, policy, new EmergencyContext() {
            @Override public void land(AirPlane p, Runway r) {
                r.emergencyLand(p);
                policy.onRunwayUsed(r);
                stats.recordLanding(p, now, true);
                log.add("R" + r.number + ": 긴급착륙 #" + p.id);
            }
            @Override public void crash(AirPlane p) {
                stats.recordCrash();
                log.add("사고! #" + p.id + " (활주로 없음)");
            }
        });
    }

    private void serveRunways() {
        for (Runway r : runways) {
            if (r.used) continue;
            AirPlane p = policy.serve(r);
            if (p == null) continue;
            r.used = true;
            policy.onRunwayUsed(r);
            if (p.id % 2 == 0) {                     // 짝수 = 착륙기
                stats.recordLanding(p, now, false);
                log.add("R" + r.number + ": 착륙 #" + p.id);
            } else {
                stats.recordTakeoff(p, now);
                log.add("R" + r.number + ": 이륙 #" + p.id);
            }
        }
    }

    /** 출력 (a) 각 큐의 내용 */
    public void printQueues() {
        for (String line : queueLines()) System.out.println(line);
    }

    /** 각 큐의 내용 (한 줄에 큐 하나). 착륙기는 #id(남은 제한시간) */
    public List<String> queueLines() {
        List<String> lines = new ArrayList<>();
        for (Runway r : runways) {
            for (int i = 0; i < r.landingQueue.size(); i++)
                lines.add("R" + r.number + " 착륙큐" + (i + 1) + ": " + r.landingQueue.get(i));
            if (r.hasTakeoffQueue) lines.add("R" + r.number + " 이륙큐 : " + r.takeoffQueue);
        }
        return lines;
    }

    /** 대기 중인 착륙기 수 (검증용) */
    public int waitingLandings() {
        int n = 0;
        for (Runway r : runways) n += r.landingSize();
        return n;
    }

    /** 대기 중인 이륙기 수 (검증용) */
    public int waitingTakeoffs() {
        int n = 0;
        for (Runway r : runways) n += r.takeoffQueue.size();
        return n;
    }

    /** 활주로 목록 (읽기 전용, 렌더러용) */
    public List<Runway> runways() { return runwaysView; }

    public boolean isIdle()      { return waitingLandings() == 0 && waitingTakeoffs() == 0; }
    public List<String> getLog() { return log; }
    public Statistics getStats() { return stats; }
    public int getNow()          { return now; }
    public String policyName()   { return policy.name(); }
}
