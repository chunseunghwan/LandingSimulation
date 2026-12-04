package pixeltower.screen;

import pixeltower.game.AssignResult;
import pixeltower.game.EmergencyCard;
import pixeltower.game.Shift;
import pixeltower.model.Runway;

import java.util.ArrayList;
import java.util.List;

/**
 * 스크린샷용 자동 플레이어 (ShiftBalanceTest의 봇과 같은 규칙):
 * 미배정 카드마다 이륙 전용 활주로 먼저, 다음 번호 순으로 비어 있는 활주로에 배정.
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

    /** 봇과 함께 n틱 진행 (근무가 끝나면 멈춤) */
    static void run(Shift s, int ticks) {
        for (int i = 0; i < ticks && !s.over(); i++) {
            assignAll(s);
            s.step();
        }
    }
}
