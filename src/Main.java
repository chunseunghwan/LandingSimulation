import landing.AirPort;
import landing.Statistics;

/**
 * 하드코딩 시나리오로 시뮬레이션 로직을 확인한다 (GUI 없음).
 * 무작위로 돌리려면 new AirPort() 를 쓰면 된다.
 */
public class Main {

    // 시간 t(1부터)에 도착하는 착륙기들의 연료. 빈 배열 = 도착 없음
    static final int[][] LANDING_FUELS = {
            {50, 40},       // t=1 : 여유 있는 착륙기 2대
            {2},            // t=2 : 연료 2 → 임계값(3) 이하라 우선 착륙
            {0, 0, 0, 0},   // t=3 : 연료 0 네 대 → 긴급 R3, R1, R2 + 사고 1대
            {},             // t=4
            {30},           // t=5
            {},             // t=6
            {},             // t=7
            {},             // t=8
    };

    // 시간 t에 도착하는 이륙기 수
    static final int[] TAKEOFF_COUNT = {2, 3, 0, 1, 0, 0, 0, 0};

    static final int PRINT_INTERVAL = 1;   // 큐·통계 출력 주기

    // 손으로 계산한 기대 로그 (시간별로 반드시 나와야 하는 사건)
    static final String[][] EXPECTED_LOG = {
            {"R1: 착륙 #2", "R2: 이륙 #3"},                                  // t=1 긴 쪽(착륙) 처리, R2는 이륙
            {"R1: 착륙 #6", "R2: 이륙 #5", "R3: 이륙 #7"},                   // t=2 임계값 이하 #6 우선 착륙
            {"R3: 긴급착륙 #8", "R1: 긴급착륙 #14", "R2: 긴급착륙 #10", "사고! #12 (활주로 없음)"}, // t=3
            {"R1: 이륙 #1", "R2: 이륙 #11"},                                 // t=4 이륙 큐가 더 길어 이륙
            {"R1: 착륙 #16"},                                                // t=5
            {"R1: 착륙 #4"},                                                 // t=6
            {"R1: 이륙 #9"},                                                 // t=7
            {},                                                              // t=8 모두 처리됨
    };

    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) {
        if (ok) pass++; else fail++;
        System.out.println((ok ? "  [PASS] " : "  [FAIL] ") + name);
    }

    public static void main(String[] args) {
        AirPort airport = new AirPort(new AirPort.Arrivals() {
            public int[] landingFuels(int t) {
                return t <= LANDING_FUELS.length ? LANDING_FUELS[t - 1] : new int[0];
            }
            public int takeoffCount(int t) {
                return t <= TAKEOFF_COUNT.length ? TAKEOFF_COUNT[t - 1] : 0;
            }
        });

        for (int t = 1; t <= LANDING_FUELS.length; t++) {
            airport.step();

            System.out.println("========== t=" + airport.getNow() + " ==========");
            for (String line : airport.getLog()) System.out.println("  " + line);
            for (String e : EXPECTED_LOG[t - 1])
                check("t=" + t + " 로그에 '" + e + "'", airport.getLog().contains(e));

            if (t % PRINT_INTERVAL == 0) {
                System.out.println("  --- 큐 상태 ---");
                airport.printQueues();
                airport.getStats().printPeriodic();
            }
        }

        Statistics s = airport.getStats();
        System.out.println("========== 최종 결과 ==========");
        System.out.printf("도착 착륙기 %d대, 착륙 %d대, 이륙 %d대%n",
                s.getArrivals(), s.getLands(), s.getTakeoffs());
        s.printPeriodic();
        s.printFinal();

        System.out.println("========== 최종 검증 ==========");
        check("도착 착륙기 8대", s.getArrivals() == 8);
        check("착륙 7대 (긴급 3 포함)", s.getLands() == 7);
        check("이륙 6대", s.getTakeoffs() == 6);
        check("긴급착륙 3대, 37.5%", s.getEmergencies() == 3 && s.emergencyRate() == 37.5);
        check("사고 1대, 12.5%", s.getCrashes() == 1 && s.crashRate() == 12.5);
        check("착륙 + 사고 + 대기 = 도착", s.getLands() + s.getCrashes() + airport.waitingLandings() == s.getArrivals());
        check("평균 착륙 대기 5/7", Math.abs(s.avgLandingWait() - 5.0 / 7) < 1e-9);
        check("평균 이륙 대기 8/6", Math.abs(s.avgTakeoffWait() - 8.0 / 6) < 1e-9);
        check("착륙 시 남은 제한시간 평균 (50+2+0+0+0+30+35)/7", Math.abs(s.avgRemainLimit() - 117.0 / 7) < 1e-9);
        check("큐가 모두 비었음", airport.waitingLandings() == 0 && airport.waitingTakeoffs() == 0);

        System.out.printf("%n결과: %d 통과, %d 실패%n", pass, fail);
    }
}
