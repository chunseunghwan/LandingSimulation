package pixeltower.game;

import pixeltower.model.AirPlane;

/** 긴급 보드의 카드 하나: 긴급 선언된 착륙기와 배정된 활주로 */
public final class EmergencyCard {
    private final AirPlane plane;
    private int reservedRunway = -1;

    EmergencyCard(AirPlane plane) { this.plane = plane; }

    public AirPlane plane()     { return plane; }
    /** 남은 틱 = 비행기의 제한 시간. 0이 되면 사고 */
    public int countdown()      { return plane.limitTime(); }
    /** 배정된 활주로 인덱스, 미배정이면 −1 */
    public int reservedRunway() { return reservedRunway; }
    public String reason()      { return "연료 부족"; }

    void reserve(int runwayIndex) { reservedRunway = runwayIndex; }
}
