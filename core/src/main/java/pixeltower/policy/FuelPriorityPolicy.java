package pixeltower.policy;

import pixeltower.model.*;

import java.util.ArrayDeque;

/**
 * 게임 전용 Lv3 알고리즘 "연료 우선" (과제 비교 출력에는 쓰지 않는다).
 * - 배정: Baseline과 같음 (가장 짧은 큐)
 * - 처리: 자기 착륙 큐 선두 중 남은 제한 시간이 가장 짧은 비행기부터 착륙.
 *   이륙 큐가 착륙 대기 합의 2배를 넘을 때만 이륙. 이륙 전용 활주로는 이륙.
 * 큐는 재정렬하지 않는다 (선두만 비교).
 */
public class FuelPriorityPolicy extends BaselinePolicy {
    @Override public String name() { return "연료 우선"; }

    @Override
    public AirPlane serve(Runway r) {
        if (!r.canLand()) return r.takeoffQueue().poll();
        ArrayDeque<AirPlane> best = null;
        for (ArrayDeque<AirPlane> q : r.landingQueues()) {
            AirPlane head = q.peek();
            if (head != null && (best == null || head.limitTime() < best.peek().limitTime())) best = q;
        }
        if (best == null || r.takeoffQueue().size() > 2 * r.landingSize()) return r.takeoffQueue().poll();
        served(best);
        return best.poll();
    }
}
