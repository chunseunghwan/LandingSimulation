package pixeltower.model;

public class Statistics {
    // 개수
    private int arrivals;      // 도착한 착륙기 수 (비율 계산의 분모)
    private int lands;         // 착륙 수 (긴급 포함)
    private int takeoffs;
    private int emergencies;
    private int crashes;

    // 합계 (평균 계산용)
    private long landingWaitSum;
    private long takeoffWaitSum;
    private long remainLimitSum;

    // 최대 큐 길이 (큐 하나 기준)
    private int maxLandingQueue;
    private int maxTakeoffQueue;

    void recordArrival() { arrivals++; }

    void recordQueueLengths(int landing, int takeoff) {
        maxLandingQueue = Math.max(maxLandingQueue, landing);
        maxTakeoffQueue = Math.max(maxTakeoffQueue, takeoff);
    }

    void recordLanding(AirPlane p, int now, boolean emergency) {
        lands++;
        landingWaitSum += now - p.arrivalTime;
        remainLimitSum += p.limitTime;   // 긴급착륙이면 0
        if (emergency) emergencies++;
    }

    void recordTakeoff(AirPlane p, int now) {
        takeoffs++;
        takeoffWaitSum += now - p.arrivalTime;
    }

    void recordCrash() { crashes++; }

    // 0으로 나누기 방지
    private double avg(long sum, int count) {
        return count == 0 ? 0.0 : (double) sum / count;
    }

    public double avgTakeoffWait() { return avg(takeoffWaitSum, takeoffs); }
    public double avgLandingWait() { return avg(landingWaitSum, lands); }
    public double avgRemainLimit() { return avg(remainLimitSum, lands); }
    public double emergencyRate()  { return avg(emergencies * 100L, arrivals); }
    public double crashRate()      { return avg(crashes * 100L, arrivals); }

    public int getLands()       { return lands; }
    public int getTakeoffs()    { return takeoffs; }
    public int getEmergencies() { return emergencies; }
    public int getCrashes()     { return crashes; }
    public int getArrivals()    { return arrivals; }
    public int getMaxLandingQueue() { return maxLandingQueue; }
    public int getMaxTakeoffQueue() { return maxTakeoffQueue; }

    /** 주기적 출력 (b)(c)(d) */
    public void printPeriodic() {
        System.out.printf("평균 이륙 대기: %.2f | 평균 착륙 대기: %.2f | 착륙 시 남은 제한시간 평균: %.2f%n",
                avgTakeoffWait(), avgLandingWait(), avgRemainLimit());
    }

    /** 시뮬레이션 종료 후 출력 */
    public void printFinal() {
        System.out.printf("긴급착륙: %d대 (%.1f%%)%n", emergencies, emergencyRate());
        System.out.printf("사고: %d대 (%.1f%%)%n", crashes, crashRate());
    }
}