package pixeltower.game;

import pixeltower.model.*;
import pixeltower.policy.SchedulingPolicy;

import java.util.ArrayDeque;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * 게임의 "느린 자동 관제": 알고리즘(inner)을 감싸서, 활주로의 선두 비행기 중 하나가 delay틱 이상 기다렸을 때만
 * 처리를 맡긴다. 그 전까지는 플레이어가 직접 처리할 기회. 막힌 활주로(폐쇄·정지)와 플레이어가 예약한 비행기가
 * 선두에 있는 활주로는 건드리지 않는다. 배정·긴급 순서는 inner 그대로.
 */
public final class AutoController implements SchedulingPolicy {
    private final SchedulingPolicy inner;
    private final IntSupplier now, delay;
    private final Predicate<Runway> blocked;
    private final Predicate<AirPlane> reserved;

    public AutoController(SchedulingPolicy inner, IntSupplier now, IntSupplier delay,
                          Predicate<Runway> blocked, Predicate<AirPlane> reserved) {
        this.inner = inner;
        this.now = now;
        this.delay = delay;
        this.blocked = blocked;
        this.reserved = reserved;
    }

    @Override public String name() { return inner.name(); }

    @Override
    public ArrayDeque<AirPlane> chooseLandingQueue(List<ArrayDeque<AirPlane>> queues) { return inner.chooseLandingQueue(queues); }

    @Override
    public ArrayDeque<AirPlane> chooseTakeoffQueue(List<ArrayDeque<AirPlane>> queues) { return inner.chooseTakeoffQueue(queues); }

    @Override
    public AirPlane serve(Runway r) {
        if (blocked.test(r)) return null;
        boolean ready = false;
        for (ArrayDeque<AirPlane> q : r.landingQueues()) {
            AirPlane h = q.peek();
            if (h == null) continue;
            if (reserved.test(h)) return null;
            ready |= now.getAsInt() - h.arrivalTime() >= delay.getAsInt();
        }
        AirPlane t = r.takeoffQueue().peek();
        if (t != null) {
            if (reserved.test(t)) return null;
            ready |= now.getAsInt() - t.arrivalTime() >= delay.getAsInt();
        }
        return ready ? inner.serve(r) : null;
    }

    @Override public int[] emergencyOrder(List<Runway> runways, int count) { return inner.emergencyOrder(runways, count); }
    @Override public void onRunwayUsed(Runway r) { inner.onRunwayUsed(r); }
}
