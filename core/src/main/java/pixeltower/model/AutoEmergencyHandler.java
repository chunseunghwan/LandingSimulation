package pixeltower.model;

import pixeltower.policy.SchedulingPolicy;

import java.util.List;

/**
 * 과제 규칙: 정책의 emergencyOrder 순서대로 활주로에 긴급 착륙,
 * 단위 시간당 최대 활주로 수만큼 처리하고 남은 비행기는 사고.
 */
public final class AutoEmergencyHandler implements EmergencyHandler {
    @Override
    public void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx) {
        int[] order = policy.emergencyOrder(runways, emergencies.size());
        for (int k = 0; k < emergencies.size(); k++) {
            if (k < order.length) ctx.land(emergencies.get(k), runways.get(order[k]));
            else ctx.crash(emergencies.get(k));
        }
    }
}
