package pixeltower.tower;

/** 비행기 → 활주로 배정 결과 */
public enum AssignResult {
    OK,
    /** 사용 중인 활주로에 배정: 조작 실수 (평판 감소 + 복행) */
    MISTAKE,
    /** 일반 착륙기는 이륙 전용 활주로에 내릴 수 없다 (벌점 없음) */
    CANNOT_LAND,
    /** 폐쇄된 활주로 (강등·화재·잔해·측풍) */
    CLOSED,
    /** 자동 배정: 쓸 수 있는 빈 활주로가 없다 (벌점 없음) */
    NO_RUNWAY,
    /** 대기 중인 비행기가 아님 */
    NOT_WAITING
}
