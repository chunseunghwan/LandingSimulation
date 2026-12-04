package pixeltower.model;

/** 긴급 처리 결과를 AirPort에 알리는 콜백 (통계·로그·정책 알림은 AirPort가 한다) */
public interface EmergencyContext {
    /** 비행기 p를 활주로 r에 긴급 착륙시킨다 */
    void land(AirPlane p, Runway r);
    /** 비행기 p가 사고 났다 */
    void crash(AirPlane p);
    /**
     * 활주로 r에 접근 중인 착륙기(긴급도 우선 큐의 선두, 없으면 번호 순 첫 비어 있지 않은 착륙 큐의 선두)를
     * 복행시킨다: 제한 시간 −2, 정책이 고른 착륙 큐 맨 뒤로 새로 삽입.
     * @return 복행한 비행기, 접근 중인 착륙기가 없으면 null
     */
    AirPlane goAround(Runway r);
}
