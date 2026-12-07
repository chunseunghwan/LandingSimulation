package pixeltower.game;

import pixeltower.model.*;

import java.util.*;

/**
 * 한 근무: 공항(느린 자동 관제) + 플레이어 조작(긴급 카드·스트립) + 시계·수당·콤보.
 * 화면은 매 틱 step()을 부르고 그리기만 한다. 랜덤은 모두 시드 하나에서.
 */
public final class Shift {
    private final GameRules rules;
    private final Loadout loadout;
    private final PlayerEmergencyHandler handler;
    private final AirPort airport;
    private final Scoring scoring;
    private final List<ScoreEvent> events = new ArrayList<>();
    private final List<ScoreEvent> eventsView = Collections.unmodifiableList(events);
    private int tick, coins, landed, tookOff, emergencies, goArounds, manual, perfect;
    private Accident accident;

    public Shift(GameRules rules, long seed) { this(rules, Loadout.base(), seed); }

    public Shift(GameRules rules, Loadout loadout, long seed) {
        this.rules = rules;
        this.loadout = loadout;
        Random rand = new Random(seed);
        this.handler = new PlayerEmergencyHandler(rules.declareAt());
        handler.setGoAroundFuel(loadout.goAroundFuel);
        this.scoring = new Scoring(loadout, rules.emergencyBonus());
        AutoController auto = new AutoController(loadout.policy(), this::now, () -> loadout.autoDelay,
                r -> false, handler::isReserved);
        this.airport = new AirPort(new GameArrivals(rules, rand), auto, loadout.config(), handler);
    }

    private int now() { return airport.getNow(); }

    /** 1틱 진행. 끝난 근무면 아무것도 안 한다 */
    public void step() {
        if (over()) return;
        airport.step();
        tick++;
        events.clear();
        scoring.tick();
        Set<AirPlane> manualSet = Collections.newSetFromMap(new IdentityHashMap<>());
        manualSet.addAll(handler.clearedLastStep());
        for (Movement m : airport.movements()) {
            ScoreEvent e = switch (m.kind()) {
                case LAND, TAKEOFF -> manualSet.contains(m.plane())
                        ? scoring.manual(m, now() - m.plane().arrivalTime())
                        : scoring.auto(m);
                case EMERGENCY_LAND -> scoring.emergency(m, 0);
                case GO_AROUND -> { scoring.breakCombo(); yield scoring.none(m); }
            };
            events.add(e);
            coins += e.coins();
            if (e.manual()) manual++;
            if (e.perfect()) perfect++;
            switch (m.kind()) {
                case LAND -> landed++;
                case EMERGENCY_LAND -> { landed++; emergencies++; }
                case TAKEOFF -> tookOff++;
                case GO_AROUND -> goArounds++;
            }
        }
        // 큐에서 기다리다 연료가 떨어진 비행기 = 플레이어가 놓친 것 → 콤보 끊김 (도착하자마자 선언은 제외)
        for (AirPlane p : handler.declaredLastStep())
            if (p.arrivalTime() != now()) { scoring.breakCombo(); break; }
        List<AirPlane> crashed = handler.crashedLastStep();
        if (!crashed.isEmpty()) {
            AirPlane p = crashed.get(0);
            accident = new Accident(tick, clock(), p.id(), Callsigns.of(p.id()), "연료 부족");
        }
    }

    /** 긴급 카드를 활주로에 배정 (다음 틱 착륙) */
    public AssignResult assign(int planeId, int runwayIndex) {
        return handler.assign(planeId, runwayIndex, airport.runways().size());
    }

    /** 스트립(큐 선두 비행기)을 활주로에 예약 (다음 틱 직접 처리) */
    public AssignResult clearStrip(int planeId, int runwayIndex) {
        return handler.reserveStrip(planeId, runwayIndex, airport.runways(), r -> false);
    }

    /** 이번 틱에 이미 예약된 활주로인지 (화면의 배정 가능 표시용) */
    public boolean runwayReserved(int runwayIndex) { return handler.runwayTaken(runwayIndex); }

    public StripBoard board() { return StripBoard.of(airport, handler, now(), loadout, rules.declareAt()); }

    public int tick()                       { return tick; }
    public boolean gameOver()               { return accident != null; }
    /** 마지막 틱까지 사고 없이 마쳤다 (남은 카드는 버린다) */
    public boolean finished()               { return accident == null && tick >= rules.shiftTicks(); }
    public boolean over()                   { return gameOver() || finished(); }
    public GameRules rules()                { return rules; }
    public Loadout loadout()                { return loadout; }
    public AirPort airport()                { return airport; }
    public List<EmergencyCard> cards()      { return handler.cards(); }
    public List<Movement> movements()       { return airport.movements(); }
    /** 이번 step의 수당 기록 (movements와 같은 순서) */
    public List<ScoreEvent> scoreEvents()   { return eventsView; }
    public Scoring scoring()                { return scoring; }
    public int coins()                      { return coins; }
    public int landed()                     { return landed; }
    public int tookOff()                    { return tookOff; }
    public int emergenciesHandled()         { return emergencies; }
    public int goArounds()                  { return goArounds; }
    public int manualCount()                { return manual; }
    public int perfectCount()               { return perfect; }
    public Optional<Accident> accident()    { return Optional.ofNullable(accident); }
    public String clock()                   { return clock(rules, tick); }

    /** 틱 → "HH:MM" (startHour부터 1틱 = 1분) */
    public static String clock(GameRules r, int tick) {
        int minutes = r.startHour() * 60 + tick;
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }
}
