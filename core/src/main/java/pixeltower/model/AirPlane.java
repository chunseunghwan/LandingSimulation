package pixeltower.model;

/** 비행기. 착륙기 = 짝수 id(연료·제한 시간 있음), 이륙기 = 홀수 id. */
public class AirPlane {
    private static int nextEven = 0, nextOdd = 1;
    final int id;
    final int arrivalTime;
    int fuel, burnRate, limitTime;

    private AirPlane(int id, int arrivalTime, int fuel, int burnRate) {
        this.id = id;
        this.arrivalTime = arrivalTime;
        this.fuel = fuel;
        this.burnRate = burnRate;
        this.limitTime = (burnRate > 0) ? fuel / burnRate : 0;
    }

    // 착륙기: 연료를 직접 지정 (하드코딩 시나리오용, 소모량 1)
    public static AirPlane landing(int now, int fuel) {
        return landing(now, fuel, 1);
    }
    // 착륙기: 연료와 단위 시간당 소모량을 지정
    public static AirPlane landing(int now, int fuel, int burnRate) {
        nextEven += 2;
        return new AirPlane(nextEven, now, fuel, burnRate);
    }
    // 이륙기: 홀수 id
    public static AirPlane takeoff(int now) {
        int id = nextOdd;
        nextOdd += 2;
        return new AirPlane(id, now, 0, 0);
    }

    // id 카운터 초기화 (시나리오를 처음부터 다시 돌릴 때)
    public static void resetIds() { nextEven = 0; nextOdd = 1; }

    public int id()            { return id; }
    public int arrivalTime()   { return arrivalTime; }
    public int limitTime()     { return limitTime; }
    public int fuel()          { return fuel; }
    public int burnRate()      { return burnRate; }
    public boolean isLanding() { return id % 2 == 0; }

    @Override
    public String toString() {
        return (id % 2 == 0) ? "#" + id + "(" + limitTime + ")" : "#" + id;
    }

    /** 1단위 시간 경과: 연료 소모, 남은 연료로 제한 시간 갱신 */
    public void tick() {
        if (burnRate <= 0) return;
        fuel -= burnRate;
        limitTime = Math.max(0, fuel / burnRate);
    }
}
