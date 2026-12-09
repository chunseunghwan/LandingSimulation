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

    /** goAround(r)와 같되 제한 시간을 fuelTicks만큼 줄인다 (게임: 자동 우회 업그레이드) */
    default AirPlane goAround(Runway r, int fuelTicks) { return goAround(r); }

    /**
     * 게임의 직접 관제: 큐 q의 선두를 활주로 r에서 일반 처리한다 (착륙기는 착륙 가능 활주로에서만).
     * r이 이번 시간에 이미 쓰였거나 q가 비었거나 착륙 불가면 아무것도 하지 않고 false.
     */
    default boolean clear(Runway r, java.util.ArrayDeque<AirPlane> q) { return false; }
}
