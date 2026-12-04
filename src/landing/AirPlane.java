package landing;

// AirPlane.java
//public class AirPlane {
//    private static int nextId = 1;
//    private final int id;
//    private int fuel;
//    private AirPlaneStatus status;
//
//    public AirPlane(AirPlaneStatus initial) {
//        this.id = nextId++;
//        this.status = initial;
//        this.fuel = (int)(Math.random() * 100) + 1;
//    }
//
//    /** 시간 1단위 경과: 착륙 대기 중인 비행기만 연료 소모 */
//    public void tick() {
//        if (status == AirPlaneStatus.WAITING_LANDING) {
//            fuel--;
//            if (isFuelEmpty()) status = AirPlaneStatus.EMERGENCY;
//        }
//    }
//
//    public boolean isFuelEmpty() { return fuel <= 0; }
//    public void land()    { status = AirPlaneStatus.LANDED; }
//    public void takeOff() { status = AirPlaneStatus.IN_FLIGHT; }
//
//    public int getFuel() { return fuel; }
//    public AirPlaneStatus getStatus() { return status; }
//    public int getId() { return id; }
//}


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

    // 착륙기: 짝수 id, 연료 무작위(1~100)
    static AirPlane landing(int now) {
        return landing(now, (int)(Math.random()*100 + 1));
    }
    // 착륙기: 연료를 직접 지정 (하드코딩 시나리오용)
    static AirPlane landing(int now, int fuel) {
        return landing(now, fuel, 1);
    }
    // 착륙기: 연료와 단위 시간당 소모량을 지정
    static AirPlane landing(int now, int fuel, int burnRate) {
        nextEven += 2;
        return new AirPlane(nextEven, now, fuel, burnRate);
    }
    // 이륙기: 홀수 id
    static AirPlane takeoff(int now) {
        int id = nextOdd;
        nextOdd += 2;
        return new AirPlane(id, now ,0 ,0);
    }

    // id 카운터 초기화 (시나리오를 처음부터 다시 돌릴 때)
    public static void resetIds() { nextEven = 0; nextOdd = 1; }

    @Override
    public String toString() {
        return (id % 2 == 0) ? "#" + id + "(" + limitTime + ")" : "#" + id;
    }

    void tick() {
        if(burnRate <= 0){return;}
        fuel -= burnRate;
        limitTime = Math.max(0, fuel / burnRate); // 남은 연료로 제한 시간 갱신
    }
}