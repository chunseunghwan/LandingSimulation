package pixeltower.model;

import pixeltower.policy.SchedulingPolicy;

import java.util.List;

/**
 * 긴급으로 선언된 착륙기들(이미 큐에서 빠짐)을 어떻게 처리할지 정한다.
 * 시뮬레이션 모드는 AutoEmergencyHandler(과제 규칙), 게임 모드는 플레이어 조작 핸들러를 쓴다.
 */
public interface EmergencyHandler {
    void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx);

    /** 착륙 대기기의 남은 제한 시간이 이 값 이하면 큐에서 빼서 긴급으로 넘긴다 (과제 규칙: 0) */
    default int declareAt() { return 0; }

    /** true면 긴급이 없어도 매 시간 handle을 빈 목록으로 부른다 (과제 규칙: false) */
    default boolean everyStep() { return false; }
}
