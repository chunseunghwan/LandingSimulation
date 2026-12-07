package pixeltower.screen;

import pixeltower.game.AssignResult;
import pixeltower.game.EmergencyCard;
import pixeltower.game.Shift;
import pixeltower.game.Strip;
import pixeltower.model.Runway;

import java.util.ArrayList;
import java.util.List;

/**
 * 스크린샷용 자동 플레이어 (ShiftBalanceTest의 봇과 같은 규칙):
 * 미배정 카드마다 이륙 전용 활주로 먼저, 다음 번호 순으로 비어 있는 활주로에 배정하고, 스트립을 틱마다 하나 직접 처리.
 */
final class DemoBot {
    private DemoBot() {}

    static void assignAll(Shift s) {
        List<Runway> rws = s.airport().runways();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < rws.size(); i++) if (!rws.get(i).canLand()) order.add(i);
        for (int i = 0; i < rws.size(); i++) if (rws.get(i).canLand()) order.add(i);
        for (EmergencyCard c : s.cards()) {
            if (c.reservedRunway() >= 0) continue;
            for (int r : order) if (s.assign(c.plane().id(), r) == AssignResult.OK) break;
        }
    }

    /** 보드의 스트립을 최대 n장 직접 처리 (착륙 먼저) */
    static void clearSome(Shift s, int n) {
        int runways = s.airport().runways().size(), done = 0;
        List<Strip> todo = new ArrayList<>(s.board().landing());
        todo.addAll(s.board().takeoff());
        for (Strip st : todo) {
            if (done >= n) return;
            if (st.reservedRunway() >= 0) continue;
            for (int k = 0; k < runways; k++) {
                int r = st.landing() ? k : runways - 1 - k;
                if (s.clearStrip(st.plane().id(), r) == AssignResult.OK) { done++; break; }
            }
        }
    }

    /** 봇과 함께 n틱 진행 (근무가 끝나면 멈춤) */
    static void run(Shift s, int ticks) {
        for (int i = 0; i < ticks && !s.over(); i++) {
            assignAll(s);
            clearSome(s, 1);
            s.step();
        }
    }
}
