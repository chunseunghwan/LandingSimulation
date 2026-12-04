package pixeltower.model;

/** 긴급 처리 결과를 AirPort에 알리는 콜백 (통계·로그·정책 알림은 AirPort가 한다) */
public interface EmergencyContext {
    /** 비행기 p를 활주로 r에 긴급 착륙시킨다 */
    void land(AirPlane p, Runway r);
    /** 비행기 p가 사고 났다 */
    void crash(AirPlane p);
}
