package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.Runway;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** 설계 §7.10의 M3 최소판: 자동 플레이어로 기본 근무의 난이도를 확인한다 */
class ShiftBalanceTest {

    /** 미배정 카드마다 이륙 전용 활주로 먼저, 다음 번호 순으로 비어 있는 활주로에 배정 */
    static void instantBot(Shift s) {
        List<Runway> rws = s.airport().runways();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rws.size(); i++) if (!rws.get(i).canLand()) order.add(i);
        for (int i = 0; i < rws.size(); i++) if (rws.get(i).canLand()) order.add(i);
        for (EmergencyCard c : s.cards()) {
            if (c.reservedRunway() >= 0) continue;
            for (int r : order) if (s.assign(c.plane().id(), r) == AssignResult.OK) break;
        }
    }

    @Test
    void instantBotSurvivesBaseShift() {
        for (long seed = 1; seed <= 20; seed++) {
            Shift s = run(seed, true);
            assertTrue(s.finished(), "seed " + seed + " " + s.accident());
            assertEquals(0, s.airport().getStats().getCrashes());
        }
    }

    @Test
    void emergenciesHappenButNotFlood() {
        double sum = 0;
        for (long seed = 1; seed <= 20; seed++) sum += run(seed, true).emergenciesHandled();
        double avg = sum / 20;
        assertTrue(avg >= 2 && avg <= 12, "평균 긴급 " + avg);
    }

    @Test
    void idleBotCrashes() {
        int over = 0;
        for (long seed = 1; seed <= 20; seed++) if (run(seed, false).gameOver()) over++;
        assertTrue(over >= 18, "게임 오버 " + over + "/20");
    }

    static Shift run(long seed, boolean bot) {
        Shift s = new Shift(GameRules.base(), seed);
        while (!s.over()) {
            if (bot) instantBot(s);
            s.step();
        }
        return s;
    }
}
