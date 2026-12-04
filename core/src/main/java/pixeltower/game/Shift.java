package pixeltower.game;

import pixeltower.model.*;
import pixeltower.policy.BaselinePolicy;

import java.util.*;

/**
 * 한 근무: 공항(자동 관제 Baseline) + 플레이어 긴급 보드 + 시계·코인·처리 수.
 * 화면은 매 틱 step()을 부르고 그리기만 한다. 랜덤은 모두 시드 하나에서.
 */
public final class Shift {
    private final GameRules rules;
    private final PlayerEmergencyHandler handler;
    private final AirPort airport;
    private int tick, coins, landed, tookOff, emergencies, goArounds;
    private Accident accident;

    public Shift(GameRules rules, long seed) {
        this.rules = rules;
        Random rand = new Random(seed);
        this.handler = new PlayerEmergencyHandler(rules.declareAt());
        this.airport = new AirPort(new GameArrivals(rules, rand), new BaselinePolicy(), AirportConfig.assignment(), handler);
    }

    /** 1틱 진행. 끝난 근무면 아무것도 안 한다 */
    public void step() {
        if (over()) return;
        airport.step();
        tick++;
        for (Movement m : airport.movements()) {
            coins += payout(m);
            switch (m.kind()) {
                case LAND -> landed++;
                case EMERGENCY_LAND -> { landed++; emergencies++; }
                case TAKEOFF -> tookOff++;
                case GO_AROUND -> goArounds++;
            }
        }
        List<AirPlane> crashed = handler.crashedLastStep();
        if (!crashed.isEmpty()) {
            AirPlane p = crashed.get(0);
            accident = new Accident(tick, clock(), p.id(), Callsigns.of(p.id()), "연료 부족");
        }
    }

    /** 이동 하나의 코인: 기종 수당, 긴급 착륙은 보너스 추가, 복행은 0 */
    public int payout(Movement m) {
        int base = PlaneType.of(m.plane().id()).payout();
        return switch (m.kind()) {
            case LAND, TAKEOFF -> base;
            case EMERGENCY_LAND -> base + rules.emergencyBonus();
            case GO_AROUND -> 0;
        };
    }

    public AssignResult assign(int planeId, int runwayIndex) {
        return handler.assign(planeId, runwayIndex, airport.runways().size());
    }

    public int tick()                     { return tick; }
    public boolean gameOver()             { return accident != null; }
    /** 마지막 틱까지 사고 없이 마쳤다 (남은 카드는 버린다) */
    public boolean finished()             { return accident == null && tick >= rules.shiftTicks(); }
    public boolean over()                 { return gameOver() || finished(); }
    public GameRules rules()              { return rules; }
    public AirPort airport()              { return airport; }
    public List<EmergencyCard> cards()    { return handler.cards(); }
    public List<Movement> movements()     { return airport.movements(); }
    public int coins()                    { return coins; }
    public int landed()                   { return landed; }
    public int tookOff()                  { return tookOff; }
    public int emergenciesHandled()       { return emergencies; }
    public int goArounds()                { return goArounds; }
    public Optional<Accident> accident()  { return Optional.ofNullable(accident); }
    public String clock()                 { return clock(rules, tick); }

    /** 틱 → "HH:MM" (startHour부터 1틱 = 1분) */
    public static String clock(GameRules r, int tick) {
        int minutes = r.startHour() * 60 + tick;
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }
}
