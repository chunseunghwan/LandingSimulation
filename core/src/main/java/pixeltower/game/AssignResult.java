package pixeltower.game;

/** 긴급 카드·스트립 배정 결과 */
public enum AssignResult {
    OK, NO_SUCH_CARD, ALREADY_ASSIGNED, NO_SUCH_RUNWAY, RUNWAY_RESERVED,
    /** 스트립: 그 비행기가 더 이상 어떤 큐의 선두가 아님 (이미 처리됨 등) */
    NO_SUCH_PLANE,
    /** 착륙기를 이륙 전용 활주로에 */
    CANNOT_LAND_HERE,
    RUNWAY_CLOSED,
    /** 하이재킹 경보로 일반 이착륙 정지 중 */
    HALTED,
    /** 기체 결함기를 R1 외 활주로에 */
    WRONG_RUNWAY
}
