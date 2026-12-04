package pixeltower.model;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * 손으로 계산한 하드코딩 시나리오 (기존 src/Main.java).
 * 시간별 기대 로그 14개 + 최종 검증 10개 = 24개 검사를 같은 이름의 동적 테스트로 옮겼다.
 */
class ScenarioTest {

    // 시간 t(1부터)에 도착하는 착륙기들의 연료. 빈 배열 = 도착 없음
    static final int[][] LANDING_FUELS = {
            {50, 40},       // t=1 : 여유 있는 착륙기 2대
            {2},            // t=2 : 연료 2 → 임계값(3) 이하라 우선 착륙
            {0, 0, 0, 0},   // t=3 : 연료 0 네 대 → 긴급 R3, R1, R2 + 사고 1대
            {},             // t=4
            {30},           // t=5
            {}, {}, {},     // t=6~8
    };

    // 시간 t에 도착하는 이륙기 수
    static final int[] TAKEOFF_COUNT = {2, 3, 0, 1, 0, 0, 0, 0};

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

    private static void check(List<DynamicTest> out, String name, boolean ok) {
        out.add(dynamicTest(name, () -> assertTrue(ok, name)));
    }

    @TestFactory
    List<DynamicTest> hardcodedScenario() {
        List<DynamicTest> t = new ArrayList<>();
        AirPort airport = new AirPort(new AirPort.Arrivals() {
            public int[] landingFuels(int s) {
                return s <= LANDING_FUELS.length ? LANDING_FUELS[s - 1] : new int[0];
            }
            public int takeoffCount(int s) {
                return s <= TAKEOFF_COUNT.length ? TAKEOFF_COUNT[s - 1] : 0;
            }
        });

        for (int s = 1; s <= LANDING_FUELS.length; s++) {
            airport.step();
            for (String e : EXPECTED_LOG[s - 1])
                check(t, "t=" + s + " 로그에 '" + e + "'", airport.getLog().contains(e));
        }

        Statistics st = airport.getStats();
        check(t, "도착 착륙기 8대", st.getArrivals() == 8);
        check(t, "착륙 7대 (긴급 3 포함)", st.getLands() == 7);
        check(t, "이륙 6대", st.getTakeoffs() == 6);
        check(t, "긴급착륙 3대, 37.5%", st.getEmergencies() == 3 && st.emergencyRate() == 37.5);
        check(t, "사고 1대, 12.5%", st.getCrashes() == 1 && st.crashRate() == 12.5);
        check(t, "착륙 + 사고 + 대기 = 도착", st.getLands() + st.getCrashes() + airport.waitingLandings() == st.getArrivals());
        check(t, "평균 착륙 대기 5/7", Math.abs(st.avgLandingWait() - 5.0 / 7) < 1e-9);
        check(t, "평균 이륙 대기 8/6", Math.abs(st.avgTakeoffWait() - 8.0 / 6) < 1e-9);
        check(t, "착륙 시 남은 제한시간 평균 (50+2+0+0+0+30+35)/7", Math.abs(st.avgRemainLimit() - 117.0 / 7) < 1e-9);
        check(t, "큐가 모두 비었음", airport.waitingLandings() == 0 && airport.waitingTakeoffs() == 0);
        return t;
    }
}
