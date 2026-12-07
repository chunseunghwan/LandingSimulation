package pixeltower.tower;

/**
 * 비행기 하나 (요청서 v2 §3.2). 착륙기: 진입(INBOUND) → 선회(HOLDING), 연료가 시간과 함께 준다.
 * 이륙기: 게이트에 서 있음(PARKED), 기다린 시간이 는다. 배정되면 USING(활주로 점유) → DONE.
 * 실패: 연료 0 → DIVERTED(회항), 대기 초과 → CANCELLED(결항).
 */
public final class Plane {
    public enum State { INBOUND, HOLDING, PARKED, USING, DONE, DIVERTED, CANCELLED }

    final int id;
    final boolean landing;
    final PlaneType type;
    final double arrivedAt;
    State state;
    double fuel, waited;
    /** 이번 상태에서 흐른 시간과 그 상태의 길이 (INBOUND·USING 애니메이션 진행률) */
    double stateTime, stateLength;
    /** 대기 중 위치 번호: 착륙기 = 홀딩 슬롯, 이륙기 = 게이트 */
    int slot = -1;
    int runway = -1;
    /** 처리 가능해진 시각 (PERFECT 판정) */
    double readyAt, startedAt;
    boolean emergency, staffHandled, massHandled, perfectStart;
    Fault fault;

    Plane(int id, boolean landing, PlaneType type, double now) {
        this.id = id;
        this.landing = landing;
        this.type = type;
        this.arrivedAt = now;
    }

    public int id()              { return id; }
    public boolean isLanding()   { return landing; }
    public PlaneType type()      { return type; }
    public State state()         { return state; }
    public double fuel()         { return fuel; }
    public double waited()       { return waited; }
    public int slot()            { return slot; }
    public int runway()          { return runway; }
    public double arrivedAt()    { return arrivedAt; }
    public boolean emergency()   { return emergency; }
    public boolean staffHandled() { return staffHandled; }
    public boolean massHandled() { return massHandled; }
    /** 긴급 유형 결함 (없으면 null): 연료 부족이 아닌 긴급 */
    public Fault fault()         { return fault; }
    /** 현재 상태 진행률 0..1 (INBOUND·USING) */
    public double progress()     { return stateLength <= 0 ? 1 : Math.min(1, stateTime / stateLength); }
    public boolean waiting()     { return state == State.INBOUND || state == State.HOLDING || state == State.PARKED; }
    public boolean gone()        { return state == State.DONE || state == State.DIVERTED || state == State.CANCELLED; }
    public String callsign()     { return Callsigns.of(id); }
}
