package landing;

enum AirPlaneStatus {
    WAITING_TAKEOFF,   // 이륙 대기
    WAITING_LANDING,   // 착륙 대기
    EMERGENCY,         // 긴급 착륙
    IN_FLIGHT,         // 이륙 완료
    LANDED             // 착륙 완료
}
