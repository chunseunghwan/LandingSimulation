package pixeltower.model;

/** 비행기. 착륙기 = 짝수 id(연료·제한 시간 있음), 이륙기 = 홀수 id. */
public class AirPlane {
    /** id 발급기: 착륙기 짝수, 이륙기 홀수. 공항마다 하나씩 → 두 공항을 번갈아 돌려도 id가 섞이지 않는다 */
    public static final class Ids {
        private int nextEven = 0, nextOdd = 1;
        int landing() { nextEven += 2; return nextEven; }
        int takeoff() { int id = nextOdd; nextOdd += 2; return id; }
    }

    private static Ids shared = new Ids();   // 공항 없이 비행기를 만드는 테스트용
    final int id;
    final int arrivalTime;
    final int initialLimit;
    int fuel, burnRate, limitTime;

    private AirPlane(int id, int arrivalTime, int fuel, int burnRate) {
        this.id = id;
        this.arrivalTime = arrivalTime;
        this.fuel = fuel;
        this.burnRate = burnRate;
        this.limitTime = (burnRate > 0) ? fuel / burnRate : 0;
        this.initialLimit = limitTime;
    }

    // 착륙기: 연료를 직접 지정 (하드코딩 시나리오용, 소모량 1)
    public static AirPlane landing(int now, int fuel) {
        return landing(now, fuel, 1);
    }
    // 착륙기: 연료와 단위 시간당 소모량을 지정
    public static AirPlane landing(int now, int fuel, int burnRate) {
        return landing(shared, now, fuel, burnRate);
    }
    public static AirPlane landing(Ids ids, int now, int fuel, int burnRate) {
        return new AirPlane(ids.landing(), now, fuel, burnRate);
    }
    // 이륙기: 홀수 id
    public static AirPlane takeoff(int now) { return takeoff(shared, now); }
    public static AirPlane takeoff(Ids ids, int now) {
        return new AirPlane(ids.takeoff(), now, 0, 0);
    }

    // 공용 id 카운터 초기화 (공항 없이 만드는 비행기용)
    public static void resetIds() { shared = new Ids(); }

    public int id()            { return id; }
    public int arrivalTime()   { return arrivalTime; }
    public int limitTime()     { return limitTime; }
    /** 도착 때의 제한 시간 (게임 연출용) */
    public int initialLimit()  { return initialLimit; }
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
