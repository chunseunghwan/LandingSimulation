package pixeltower.game;

import pixeltower.model.Movement;

/** 이동 하나의 수당 기록 (화면의 코인 팝업·PERFECT 연출용) */
public record ScoreEvent(Movement movement, int coins, boolean manual, boolean perfect, int combo) {}
