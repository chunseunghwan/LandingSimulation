package pixeltower.model;

/**
 * 이번 시간에 활주로에서 일어난 이동 하나 (화면 애니메이션·코인 계산용).
 * @param runwayIndex 활주로 인덱스 (R번호 − 1)
 */
public record Movement(int runwayIndex, AirPlane plane, Kind kind) {
    public enum Kind { LAND, TAKEOFF, EMERGENCY_LAND, GO_AROUND }
}
