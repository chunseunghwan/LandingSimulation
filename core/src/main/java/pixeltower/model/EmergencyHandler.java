package pixeltower.model;

import pixeltower.policy.SchedulingPolicy;

import java.util.List;

/**
 * 제한 시간이 0이 된 착륙기들(이미 큐에서 빠짐)을 어떻게 처리할지 정한다.
 * 시뮬레이션 모드는 AutoEmergencyHandler(과제 규칙), 게임 모드는 플레이어 조작 핸들러를 쓴다.
 */
public interface EmergencyHandler {
    void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx);
}
