package pixeltower.policy;

import pixeltower.model.*;

import java.util.*;

/**
 * LRU(Least Recently Used) 정책. 큐는 재정렬할 수 없으므로 큐 내부가 아니라 "선택"에만 LRU를 쓴다.
 * Baseline과 다른 점은 아래 세 군데뿐이다 (나머지 규칙과 판단은 동일).
 *
 * 1) 배정 tie-break: 길이가 같은 큐 중 가장 오래 "배정받지" 않은 큐 (R1 큐1 쏠림 방지)
 * 2) 착륙 큐 선택: 같은 활주로의 착륙 큐 2개 중 가장 오래 "서비스받지" 못한 큐 (기아 방지)
 *    단, 임계값 이하 선두가 있으면 그쪽이 먼저 (긴급도 > LRU)
 * 3) 긴급 활주로: 1대는 명세대로 R3, 2대 이상이면 R3 다음 R1/R2 중 가장 오래 쓰지 않은 활주로부터
 *
 * "시간"은 논리 시계(사건마다 1 증가)를 쓰며, 한 번도 쓰이지 않은 대상이 가장 오래된 것으로 본다.
 */
public class LruPolicy extends BaselinePolicy {
    private static final int R3 = 2;

    private long clock = 0;
    private final Map<Object, Long> lastAssigned = new IdentityHashMap<>();
    private final Map<Object, Long> lastServed = new IdentityHashMap<>();
    private final Map<Object, Long> lastUsed = new IdentityHashMap<>();

    // 규칙별 on/off (어느 규칙이 효과를 내는지 분리 실험용). 꺼진 규칙은 Baseline 동작
    private final boolean useTieBreak, useQueuePick, useEmergency;

    public LruPolicy() { this(true, true, true); }

    public LruPolicy(boolean tieBreak, boolean queuePick, boolean emergency) {
        this.useTieBreak = tieBreak;
        this.useQueuePick = queuePick;
        this.useEmergency = emergency;
    }

    @Override public String name() {
        if (useTieBreak && useQueuePick && useEmergency) return "LRU";
        List<String> on = new ArrayList<>();
        if (useTieBreak) on.add("배정");
        if (useQueuePick) on.add("큐선택");
        if (useEmergency) on.add("긴급");
        return "LRU(" + (on.isEmpty() ? "없음" : String.join("+", on)) + ")";
    }

    private static long stamp(Map<Object, Long> m, Object k) { return m.getOrDefault(k, -1L); }

    // 1) 배정 tie-break
    @Override
    protected ArrayDeque<AirPlane> tieBreak(List<ArrayDeque<AirPlane>> ties) {
        if (!useTieBreak) return super.tieBreak(ties);
        ArrayDeque<AirPlane> best = ties.get(0);
        for (ArrayDeque<AirPlane> q : ties)
            if (stamp(lastAssigned, q) < stamp(lastAssigned, best)) best = q;
        return best;
    }

    @Override protected void assigned(ArrayDeque<AirPlane> q) { lastAssigned.put(q, ++clock); }

    // 2) 착륙 큐 선택
    @Override
    protected ArrayDeque<AirPlane> pickLandingQueue(Runway r) {
        if (!useQueuePick) return super.pickLandingQueue(r);
        ArrayDeque<AirPlane> best = null;
        for (ArrayDeque<AirPlane> q : r.landingQueues()) {
            if (q.isEmpty()) continue;
            if (best == null || stamp(lastServed, q) < stamp(lastServed, best)) best = q;
        }
        return best;
    }

    @Override protected void served(ArrayDeque<AirPlane> q) { lastServed.put(q, ++clock); }

    // 3) 긴급 활주로 순서
    @Override
    public int[] emergencyOrder(Runway[] runways, int count) {
        if (!useEmergency) return super.emergencyOrder(runways, count);
        int n = Math.min(count, runways.length);
        if (n == 0) return new int[0];
        List<Integer> others = new ArrayList<>();
        for (int i = 0; i < runways.length; i++) if (i != R3) others.add(i);
        others.sort(Comparator.comparingLong(i -> stamp(lastUsed, runways[i])));  // 안정 정렬: 동률이면 R1 먼저
        int[] order = new int[n];
        order[0] = R3;
        for (int i = 1; i < n; i++) order[i] = others.get(i - 1);
        return order;
    }

    @Override public void onRunwayUsed(Runway r) { lastUsed.put(r, ++clock); }
}
