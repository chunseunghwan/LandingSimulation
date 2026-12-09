package pixeltower.policy;

import pixeltower.model.*;

import java.util.*;

/**
 * 스케줄링 정책: 시뮬레이션에서 "선택"이 필요한 세 지점을 분리한다.
 * 명세 규칙(긴급 최우선, 시간당 긴급 최대 3대, R3 일반 착륙 금지, 큐 재정렬 금지)은
 * AirPort가 강제하고, 정책은 그 안에서 고르기만 한다.
 * 상태를 가질 수 있으므로 시뮬레이션마다 새 인스턴스를 쓴다.
 */
public interface SchedulingPolicy {
    String name();

    /** 새 착륙기를 넣을 큐 (후보: 모든 착륙 큐, 과제 구성에서 4개) */
    ArrayDeque<AirPlane> chooseLandingQueue(List<ArrayDeque<AirPlane>> queues);

    /** 새 이륙기를 넣을 큐 (후보: 모든 이륙 큐, 과제 구성에서 3개) */
    ArrayDeque<AirPlane> chooseTakeoffQueue(List<ArrayDeque<AirPlane>> queues);

    /** 활주로 r의 이번 시간 일반 처리: 자기 큐의 앞에서 하나 꺼내 반환, 없으면 null */
    AirPlane serve(Runway r);

    /**
     * 긴급착륙에 쓸 활주로 인덱스 순서 (runways 목록 기준).
     * 길이는 min(count, 활주로 수). 이륙 전용 활주로(번호 순)가 항상 먼저 (과제: 1대면 R3).
     */
    int[] emergencyOrder(List<Runway> runways, int count);

    /** 활주로가 (일반이든 긴급이든) 사용됐을 때 알림 */
    default void onRunwayUsed(Runway r) {}
}
