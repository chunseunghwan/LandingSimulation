package landing;

import landing.Statistics;
import java.util.*;


public class AirPort {
    private final Runway[] runways = {
            new Runway(1, true), new Runway(2, true), new Runway(3, false)
    };
    private final int[] emergencyOrder = {2, 0, 1};    // 긴급착륙 순서: R3 → R1 → R2
    private final Statistics stats = new Statistics();
    private final Random rand = new Random();
    private final List<String> log = new ArrayList<>(); // 이번 시간에 일어난 일
    private int now = 0;

    /** 한 시간 단위 진행 */
    public void step() {
        now++;
        log.clear();
        for (Runway r : runways) r.reset();

        updateLimitTime();   // 1. 대기 중인 착륙기 제한 시간 감소
        arrive();            // 2. 새 비행기 도착 (방금 온 비행기는 이번 시간에 감소 안 함)
        handleEmergency();   // 3. 제한 시간 0인 비행기 긴급착륙 또는 사고
        serveRunways();      // 4. 남은 활주로 일반 이착륙
    }

    private void updateLimitTime() {
        for (Runway r : runways)
            for (ArrayDeque<AirPlane> q : r.landingQueue)
                for (AirPlane p : q) p.tick();
    }

    private void arrive() {
        int n = rand.nextInt(4);                     // 0~3대
        for (int i = 0; i < n; i++) {
            AirPlane p = AirPlane.landing(now);
            shortestLandingQueue().offer(p);
            stats.recordArrival();
            log.add("착륙 대기 도착 #" + p.id + "(limit=" + p.limitTime + ")");
        }
        int m = rand.nextInt(4);
        for (int i = 0; i < m; i++) {
            AirPlane p = AirPlane.takeoff(now);
            shortestTakeoffQueue().offer(p);
            log.add("이륙 대기 도착 #" + p.id);
        }
    }

    private ArrayDeque<AirPlane> shortestLandingQueue() {
        ArrayDeque<AirPlane> best = null;
        for (Runway r : runways)
            for (ArrayDeque<AirPlane> q : r.landingQueue)
                if (best == null || q.size() < best.size()) best = q;
        return best;
    }

    private ArrayDeque<AirPlane> shortestTakeoffQueue() {
        ArrayDeque<AirPlane> best = null;
        for (Runway r : runways)
            if (best == null || r.takeoffQueue.size() < best.size()) best = r.takeoffQueue;
        return best;
    }

    private void handleEmergency() {
        List<AirPlane> emergencies = new ArrayList<>();
        for (Runway r : runways)
            for (ArrayDeque<AirPlane> q : r.landingQueue) {
                Iterator<AirPlane> it = q.iterator();
                while (it.hasNext()) {
                    AirPlane p = it.next();
                    if (p.limitTime == 0) { emergencies.add(p); it.remove(); }
                }
            }

        int k = 0;
        for (AirPlane p : emergencies) {
            if (k < emergencyOrder.length) {
                Runway r = runways[emergencyOrder[k++]];
                r.emergencyLand(p);
                stats.recordLanding(p, now, true);
                log.add("R" + r.numder + ": 긴급착륙 #" + p.id);
            } else {
                stats.recordCrash();
                log.add("사고! #" + p.id + " (활주로 없음)");
            }
        }
    }

    private void serveRunways() {
        for (Runway r : runways) {
            if (r.used) continue;
            AirPlane p = r.serve();
            if (p == null) continue;
            if (p.id % 2 == 0) {                     // 짝수 = 착륙기
                stats.recordLanding(p, now, false);
                log.add("R" + r.numder + ": 착륙 #" + p.id);
            } else {
                stats.recordTakeoff(p, now);
                log.add("R" + r.numder + ": 이륙 #" + p.id);
            }
        }
    }

    /** 출력 (a) 각 큐의 내용 */
    public void printQueues() {
        for (Runway r : runways) {
            for (int i = 0; i < r.landingQueue.size(); i++)
                System.out.println("R" + r.numder + " 착륙큐" + (i + 1) + ": " + r.landingQueue.get(i));
            System.out.println("R" + r.numder + " 이륙큐 : " + r.takeoffQueue);
        }
    }

    public List<String> getLog() { return log; }
    public Statistics getStats() { return stats; }
    public int getNow()          { return now; }
}
