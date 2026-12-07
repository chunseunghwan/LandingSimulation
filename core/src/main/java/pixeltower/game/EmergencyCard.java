package pixeltower.game;

import pixeltower.model.AirPlane;

/** 긴급 보드의 카드 하나: 긴급 선언된 착륙기, 유형, 카운트다운, 배정된 활주로 */
public final class EmergencyCard {
    private final AirPlane plane;
    private final EmergencyType type;
    private int own;                 // 연료 부족 외 유형의 자체 카운트다운
    private int reservedRunway = -1;
    private final boolean tagged;

    EmergencyCard(AirPlane plane) { this(plane, EmergencyType.FUEL, 0, false); }

    EmergencyCard(AirPlane plane, EmergencyType type, int countdown, boolean tagged) {
        this.plane = plane;
        this.type = type;
        this.own = countdown;
        this.tagged = tagged;
    }

    public AirPlane plane()      { return plane; }
    public EmergencyType type()  { return type; }
    /** 남은 틱. 0이 되면 사고. 연료 부족 = 제한 시간, 그 밖 = min(자체 카운트다운, 제한 시간) */
    public int countdown()       { return type == EmergencyType.FUEL ? plane.limitTime() : Math.min(own, plane.limitTime()); }
    /** 배정된 활주로 인덱스, 미배정이면 −1 */
    public int reservedRunway()  { return reservedRunway; }
    public String reason()       { return type.nameKo(); }
    /** 쌍안경으로 미리 표시해 둔 비행기였는지 */
    public boolean tagged()      { return tagged; }

    void reserve(int runwayIndex) { reservedRunway = runwayIndex; }
    void tickOwn()                { if (own > 0) own--; }
}
