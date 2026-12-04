package pixeltower.model;

import java.util.*;

/** 활주로: 자기 큐와 이번 시간 사용 여부만 가진다. 무엇을 처리할지는 SchedulingPolicy가 정한다. */
public class Runway {
    static final int THRESHOLD = 3;   // 선두 착륙기 limitTime이 이 값 이하면 우선 착륙

    final int number;
    final boolean canLand;
    final boolean hasTakeoffQueue;
    final List<ArrayDeque<AirPlane>> landingQueue;
    final ArrayDeque<AirPlane> takeoffQueue;   // hasTakeoffQueue=false면 항상 비어 있음
    boolean used;

    /** 과제 구성용: 착륙 가능하면 착륙 큐 2개, 이륙 큐는 항상 1개 */
    public Runway(int number, boolean canLand) {
        this(number, new RunwaySpec(canLand, canLand ? 2 : 0, true));
    }

    public Runway(int number, RunwaySpec spec) {
        this.number = number;
        this.canLand = spec.canLand();
        this.hasTakeoffQueue = spec.hasTakeoffQueue();
        List<ArrayDeque<AirPlane>> qs = new ArrayList<>();
        for (int i = 0; i < spec.landingQueues(); i++) qs.add(new ArrayDeque<>());
        this.landingQueue = List.copyOf(qs);
        this.takeoffQueue = new ArrayDeque<>();
    }

    public int number()                              { return number; }
    public boolean canLand()                         { return canLand; }
    public boolean hasTakeoffQueue()                 { return hasTakeoffQueue; }
    /** 이번 단위 시간에 이미 사용됐는지 (렌더러·긴급 핸들러용) */
    public boolean used()                            { return used; }
    public List<ArrayDeque<AirPlane>> landingQueues() { return landingQueue; }
    public ArrayDeque<AirPlane> takeoffQueue()       { return takeoffQueue; }

    void reset() { used = false; }                  // 매 시간 시작 시 호출

    // 긴급착륙: 어느 활주로든 가능
    void emergencyLand(AirPlane p) { used = true; }

    /** 선두 착륙기 중 limitTime이 임계값 이하인 가장 급한 큐, 없으면 null */
    public ArrayDeque<AirPlane> urgentQueue() {
        ArrayDeque<AirPlane> urgent = null;
        for (ArrayDeque<AirPlane> q : landingQueue) {
            AirPlane head = q.peek();
            if (head == null || head.limitTime > THRESHOLD) continue;
            if (urgent == null || head.limitTime < urgent.peek().limitTime) urgent = q;
        }
        return urgent;
    }

    public int landingSize() {
        return landingQueue.stream().mapToInt(ArrayDeque::size).sum();
    }
}
