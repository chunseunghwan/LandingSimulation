package pixeltower.game;

/** 사고 경위 (게임 오버 화면용) */
public record Accident(int tick, String clock, int planeId, String callsign, String reason) {
    /** 예: "10:32 KE402 연료 부족, 미배정" */
    public String text() { return clock + " " + callsign + " " + reason + ", 미배정"; }
}
