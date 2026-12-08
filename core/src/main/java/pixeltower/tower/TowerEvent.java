package pixeltower.tower;

/**
 * 엔진이 화면에 알리는 일 (팝업·소리·흔들림). drainEvents()로 한 번만 받는다.
 * gold·rep = 이번 일로 바뀐 양 (rep는 보험으로 막히면 0), combo = 처리 뒤 콤보.
 */
public record TowerEvent(Kind kind, int planeId, int runway, int gold, int rep, boolean manual,
                         boolean perfect, int combo, String text) {
    public enum Kind {
        HANDLED, RESCUED, DIVERTED, CANCELLED, MISTAKE, EMERGENCY, INSURED,
        DEMOTED, MASS_CLEARANCE, FIRE, DEBRIS, TRUCK, EVENT_START, VIP_LATE,
        /** 외신 보도 시작 (국제 공항부터 사고) */
        SCRUTINY,
        /** 언론 통제로 사고 기록을 지움 */
        HUSHED
    }

    static TowerEvent of(Kind k, int planeId, int runway) {
        return new TowerEvent(k, planeId, runway, 0, 0, false, false, 0, "");
    }

    static TowerEvent text(Kind k, String text) {
        return new TowerEvent(k, -1, -1, 0, 0, false, false, 0, text);
    }
}
