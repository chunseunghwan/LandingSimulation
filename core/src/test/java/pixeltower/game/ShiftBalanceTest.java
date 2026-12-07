package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.Runway;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** 설계 §10 밸런스: 봇 세 종류로 기본 근무의 난이도와 직접 관제의 이득을 확인한다 */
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

    /** 사람 손 속도 수준의 직접 관제: 틱마다 스트립 최대 perTick장 (급한 착륙기 먼저) */
    static void activeBot(Shift s, int perTick) {
        instantBot(s);
        int n = s.airport().runways().size(), done = 0;
        List<Strip> todo = new ArrayList<>(s.board().landing());
        todo.addAll(s.board().takeoff());
        for (Strip st : todo) {
            if (done >= perTick) break;
            if (st.reservedRunway() >= 0) continue;
            for (int k = 0; k < n; k++) {
                int r = st.landing() ? k : n - 1 - k;     // 이륙은 이륙 전용 활주로부터
                if (s.clearStrip(st.plane().id(), r) == AssignResult.OK) { done++; break; }
            }
        }
    }

    enum Bot { IDLE, EMERGENCY_ONLY, ACTIVE }

    static Shift run(long seed, Bot bot) {
        Shift s = new Shift(GameRules.base(), seed);
        while (!s.over()) {
            if (bot == Bot.EMERGENCY_ONLY) instantBot(s);
            if (bot == Bot.ACTIVE) activeBot(s, 1);
            s.step();
        }
        return s;
    }

    @Test
    void emergencyOnlyBotSurvivesBaseShift() {
        for (long seed = 1; seed <= 20; seed++) {
            Shift s = run(seed, Bot.EMERGENCY_ONLY);
            assertTrue(s.finished(), "seed " + seed + " " + s.accident());
        }
    }

    @Test
    void activeBotEarnsMuchMore() {
        double active = 0, passive = 0;
        for (long seed = 1; seed <= 20; seed++) {
            Shift a = run(seed, Bot.ACTIVE);
            assertTrue(a.finished(), "seed " + seed + " " + a.accident());
            active += a.coins();
            passive += run(seed, Bot.EMERGENCY_ONLY).coins();
        }
        assertTrue(active >= passive * 1.6, "직접 " + active / 20 + " / 긴급만 " + passive / 20);
    }

    @Test
    void emergenciesHappenButNotFlood() {
        double sum = 0;
        for (long seed = 1; seed <= 20; seed++) sum += run(seed, Bot.EMERGENCY_ONLY).emergenciesHandled();
        double avg = sum / 20;
        assertTrue(avg >= 2 && avg <= 12, "평균 긴급 " + avg);
    }

    @Test
    void idleBotCrashes() {
        int over = 0;
        for (long seed = 1; seed <= 20; seed++) if (run(seed, Bot.IDLE).gameOver()) over++;
        assertTrue(over >= 18, "게임 오버 " + over + "/20");
    }
}
