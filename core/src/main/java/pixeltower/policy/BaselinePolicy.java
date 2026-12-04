package pixeltower.policy;

import pixeltower.model.*;

import java.util.*;

/**
 * 기존 알고리즘 (정책 분리 전 Runway.serve / AirPort 로직과 동일한 동작).
 * - 배정: 가장 짧은 큐, 동률이면 앞 순서
 * - 처리: 임계값 이하 선두 착륙기 우선 → 착륙 큐 합 ≥ 이륙 큐면 긴 착륙 큐에서 착륙 → 아니면 이륙
 * - 긴급: 이륙 전용 활주로(번호 순) → 착륙 가능 활주로(번호 순). 과제 구성에서는 R3 → R1 → R2
 */
public class BaselinePolicy implements SchedulingPolicy {
    @Override public String name() { return "Baseline"; }

    @Override
    public ArrayDeque<AirPlane> chooseLandingQueue(List<ArrayDeque<AirPlane>> queues) {
        return shortest(queues);
    }

    @Override
    public ArrayDeque<AirPlane> chooseTakeoffQueue(List<ArrayDeque<AirPlane>> queues) {
        return shortest(queues);
    }

    /** 가장 짧은 큐들 중 tie-break로 하나 선택 */
    protected ArrayDeque<AirPlane> shortest(List<ArrayDeque<AirPlane>> queues) {
        int min = Integer.MAX_VALUE;
        for (ArrayDeque<AirPlane> q : queues) min = Math.min(min, q.size());
        List<ArrayDeque<AirPlane>> ties = new ArrayList<>();
        for (ArrayDeque<AirPlane> q : queues) if (q.size() == min) ties.add(q);
        ArrayDeque<AirPlane> q = tieBreak(ties);
        assigned(q);
        return q;
    }

    protected ArrayDeque<AirPlane> tieBreak(List<ArrayDeque<AirPlane>> ties) { return ties.get(0); }
    protected void assigned(ArrayDeque<AirPlane> q) {}

    @Override
    public AirPlane serve(Runway r) {
        if (!r.canLand()) return r.takeoffQueue().poll();          // R3: 이륙만

        ArrayDeque<AirPlane> urgent = r.urgentQueue();          // 1) 긴급도 우선
        if (urgent != null) return pollLanding(urgent);

        int landing = r.landingSize();
        if (landing == 0 && r.takeoffQueue().isEmpty()) return null;
        if (landing >= r.takeoffQueue().size())                   // 2) 착륙
            return pollLanding(pickLandingQueue(r));
        return r.takeoffQueue().poll();                           // 3) 이륙
    }

    /** 같은 활주로의 착륙 큐 중 가장 긴 큐, 동률이면 앞 순서 (비어 있지 않은 큐가 있을 때만 호출) */
    protected ArrayDeque<AirPlane> pickLandingQueue(Runway r) {
        ArrayDeque<AirPlane> best = null;
        for (ArrayDeque<AirPlane> q : r.landingQueues())
            if (best == null || q.size() > best.size()) best = q;
        return best;
    }

    private AirPlane pollLanding(ArrayDeque<AirPlane> q) {
        served(q);
        return q.poll();
    }

    protected void served(ArrayDeque<AirPlane> q) {}

    @Override
    public int[] emergencyOrder(List<Runway> runways, int count) {
        List<Integer> landable = landableIndices(runways);
        return emergencyOrder(runways, count, landable);
    }

    /** 이륙 전용 활주로 인덱스(번호 순) 다음에 landable 순서를 이어 붙여 앞에서 count개 */
    protected static int[] emergencyOrder(List<Runway> runways, int count, List<Integer> landable) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < runways.size(); i++) if (!runways.get(i).canLand()) order.add(i);
        order.addAll(landable);
        int n = Math.min(count, order.size());
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = order.get(i);
        return out;
    }

    /** 착륙 가능 활주로 인덱스 (번호 순) */
    protected static List<Integer> landableIndices(List<Runway> runways) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < runways.size(); i++) if (runways.get(i).canLand()) idx.add(i);
        return idx;
    }
}
