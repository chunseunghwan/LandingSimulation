package pixeltower.tower;

/** 활주로 하나: 점유 중인 비행기, 폐쇄(강등·화재·잔해·측풍), 직원 대기 */
public final class Runway {
    final int index;
    final boolean takeoffOnly;
    /** 등급 상한을 넘어 일시 폐쇄 (강등) */
    boolean locked;
    Plane occupant;
    double fire, debrisTimer, wind;
    int debris;
    boolean truck;
    double truckLeft;
    double staffWait, lastUsed = -1e9;
    boolean staffed;

    Runway(int index, boolean takeoffOnly) {
        this.index = index;
        this.takeoffOnly = takeoffOnly;
    }

    public int index()            { return index; }
    public boolean takeoffOnly()  { return takeoffOnly; }
    public boolean locked()       { return locked; }
    public Plane occupant()       { return occupant; }
    public boolean busy()         { return occupant != null; }
    public boolean staffed()      { return staffed; }
    /** 화재 남은 시간 (0이면 불 없음) */
    public double fire()          { return fire; }
    public boolean truck()        { return truck; }
    public int debris()           { return debris; }
    public double wind()          { return wind; }
    /** 폐쇄: 강등 잠금, 불, 잔해, 측풍 */
    public boolean closed()       { return locked || fire > 0 || debris > 0 || wind > 0; }
}
