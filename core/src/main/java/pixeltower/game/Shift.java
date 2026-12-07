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
    private final Incidents incidents;
    private final Random rand;
    /** 곧 긴급을 선언할 대기 착륙기 (쌍안경에 연기로 보인다): id → 결함 */
    private final Map<Integer, Fault> faults = new LinkedHashMap<>();
    private final List<ShiftEvents.Event> plan;
    private int vipId = -1;
    private boolean vipPending, vipLate;
    public static final int VIP_LATE_TICKS = 10, VIP_PENALTY = 50;
    private final List<ScoreEvent> events = new ArrayList<>();
    private final List<ScoreEvent> eventsView = Collections.unmodifiableList(events);
    private int tick, coins, landed, tookOff, emergencies, goArounds, manual, perfect;
    private Accident accident;

    public Shift(GameRules rules, long seed) { this(rules, Loadout.base(), seed); }

    /** 결함: 유형, 선언할 틱(step 번호), 쌍안경으로 표시했는지 */
    public static final class Fault {
        public final EmergencyType type;
        final int declareTick;
        boolean tagged;
        Fault(EmergencyType type, int declareTick) { this.type = type; this.declareTick = declareTick; }
        public boolean tagged() { return tagged; }
    }

    public Shift(GameRules rules, Loadout loadout, long seed) { this(rules, loadout, seed, null); }

    /** events = 이벤트 일정 (null이면 시드로 정한다) */
    public Shift(GameRules rules, Loadout loadout, long seed, List<ShiftEvents.Event> events) {
        rules = loadout.rules(rules);
        this.rules = rules;
        this.loadout = loadout;
        this.rand = new Random(seed);
        this.handler = new PlayerEmergencyHandler(rules.declareAt());
        handler.setGoAroundFuel(loadout.goAroundFuel);
        handler.setGrace(loadout.grace);
        this.scoring = new Scoring(loadout, rules.emergencyBonus());
        AutoController auto = new AutoController(loadout.policy(), this::now, this::autoDelay,
                this::blocked, handler::isReserved);
        int runways = loadout.config().runways().size();
        this.plan = events != null ? List.copyOf(events) : ShiftEvents.plan(loadout, new Random(seed * 31 + 7), rules.shiftTicks(), runways);
        this.airport = new AirPort(new GameArrivals(rules, rand, this::rateMul), auto, loadout.config(), handler);
        this.incidents = new Incidents(runways, loadout);
    }

    private int now() { return airport.getNow(); }

    /** 자동 관제가 쓰지 않을 활주로: 폐쇄 중이거나 하이재킹 정지 */
    private int assistReady;

    /** 부관제사(#29): 쿨다운마다 미배정 연료 부족 카드 하나를 비어 있는 활주로에 배정 */
    private void assist() {
        if (loadout.assistantCooldown <= 0 || tick < assistReady) return;
        for (EmergencyCard c : cards()) {
            if (c.type() != EmergencyType.FUEL || c.reservedRunway() >= 0) continue;
            for (int r = 0; r < airport.runways().size(); r++)
                if (assign(c.plane().id(), r) == AssignResult.OK) { assistReady = tick + loadout.assistantCooldown; return; }
        }
    }

    private int autoDelay() { return loadout.autoDelay + (active(ShiftEvents.Kind.FOG) ? loadout.fogDelay : 0); }

    /** 도착량 배율: step 중에는 airport.getNow()가 이번 틱 */
    public static final double RUSH_MUL = 1.4;

    private double rateMul() {
        for (ShiftEvents.Event e : plan) if (e.kind() == ShiftEvents.Kind.RUSH && e.activeAt(now())) return RUSH_MUL;
        return 1.0;
    }

    private boolean active(ShiftEvents.Kind k) {
        for (ShiftEvents.Event e : plan) if (e.kind() == k && e.activeAt(now())) return true;
        return false;
    }

    private boolean blocked(Runway r) { return incidents.closed(r.number() - 1) || halted(); }

    /** 1틱 진행. 끝난 근무면 아무것도 안 한다 */
    public void step() {
        if (over()) return;
        scheduleFaults();
        assist();
        airport.step();
        tick++;
        events.clear();
        scoring.tick();
        incidents.tick();
        Map<AirPlane, Integer> extra = new IdentityHashMap<>();
        for (PlayerEmergencyHandler.Landed ld : handler.landedLastStep()) {
            switch (ld.card().type()) {
                case ENGINE_FIRE -> incidents.fire(ld.runway());
                case BIRD_STRIKE -> incidents.debris(ld.runway(), rand);
                case MEDICAL -> extra.put(ld.card().plane(), ld.countdown() * 5);
                default -> {}
            }
            if (ld.card().tagged()) extra.merge(ld.card().plane(), EARLY_BONUS, Integer::sum);
        }
        for (ShiftEvents.Event e : startedThisStep()) {
            if (e.kind() == ShiftEvents.Kind.CROSSWIND && rand.nextDouble() < loadout.windMul)
                incidents.crosswind(e.runway(), e.length());
            if (e.kind() == ShiftEvents.Kind.VIP && vipId < 0) vipPending = true;
        }
        if (vipPending)       // 이벤트 뒤 처음 도착한 착륙기가 VIP
            for (AirPlane p : waitingLandingPlanes())
                if (p.arrivalTime() == now()) { vipId = p.id(); vipPending = false; break; }
        Set<AirPlane> manualSet = Collections.newSetFromMap(new IdentityHashMap<>());
        manualSet.addAll(handler.clearedLastStep());
        for (Movement m : airport.movements()) {
            ScoreEvent e = switch (m.kind()) {
                case LAND, TAKEOFF -> manualSet.contains(m.plane())
                        ? scoring.manual(m, now() - m.plane().arrivalTime())
                        : scoring.auto(m);
                case EMERGENCY_LAND -> scoring.emergency(m, extra.getOrDefault(m.plane(), 0));
                case GO_AROUND -> { scoring.breakCombo(); yield scoring.none(m); }
            };
            if (e.manual() && m.plane().id() == vipId)
                e = new ScoreEvent(m, e.coins() + loadout.vipBonus, true, e.perfect(), e.combo());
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
        if (vipId >= 0 && !vipLate) {
            for (AirPlane p : waitingLandingPlanes())
                if (p.id() == vipId && now() - p.arrivalTime() > VIP_LATE_TICKS) { vipLate = true; coins -= VIP_PENALTY; }
        }
        // 큐에서 기다리다 연료가 떨어진 비행기 = 플레이어가 놓친 것 → 콤보 끊김 (도착하자마자 선언은 제외)
        for (AirPlane p : handler.declaredLastStep())
            if (p.arrivalTime() != now()) { scoring.breakCombo(); break; }
        List<EmergencyCard> crashed = handler.crashedCardsLastStep();
        if (!crashed.isEmpty()) {
            EmergencyCard c = crashed.get(0);
            accident = new Accident(tick, clock(), c.plane().id(), Callsigns.of(c.plane().id()), c.reason());
        }
    }

    /** 쌍안경으로 미리 표시한 결함기가 선언되면 받는 보너스 */
    public static final int EARLY_BONUS = 30;

    /** 다음 step 전에: 새 결함을 확률로 만들고, 때가 된 결함은 선언시킨다 */
    private void scheduleFaults() {
        int next = tick + 1;
        if (loadout.typeChance > 0 && rand.nextDouble() < loadout.typeChance) {
            EmergencyType t = pickType();
            List<AirPlane> fresh = new ArrayList<>();
            for (AirPlane p : waitingLandingPlanes())
                if (p.arrivalTime() == now() && !faults.containsKey(p.id())) fresh.add(p);
            // 방금 도착한 비행기가 1~2틱 뒤 선언 (자동 관제 지연 4틱 전): 그 사이 쌍안경에 연기로 보인다
            if (t != null && !fresh.isEmpty())
                faults.put(fresh.get(rand.nextInt(fresh.size())).id(), new Fault(t, next + 1 + rand.nextInt(2)));
        }
        Set<Integer> waiting = new HashSet<>();
        for (AirPlane p : waitingLandingPlanes()) waiting.add(p.id());
        faults.entrySet().removeIf(e -> !waiting.contains(e.getKey()));    // 이미 내린 비행기의 결함은 사라진다
        for (Iterator<Map.Entry<Integer, Fault>> it = faults.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Fault> e = it.next();
            if (e.getValue().declareTick > next) continue;
            handler.forceDeclare(e.getKey(), e.getValue().type, e.getValue().tagged);
            it.remove();
        }
    }

    /** 이 등급에서 열린 유형 중 비중대로 하나 (연료 부족 제외), 없으면 null */
    private EmergencyType pickType() {
        double total = 0;
        for (EmergencyType t : EmergencyType.values()) total += weight(t);
        if (total <= 0) return null;
        double x = rand.nextDouble() * total;
        for (EmergencyType t : EmergencyType.values()) {
            x -= weight(t);
            if (x < 0 && weight(t) > 0) return t;
        }
        return null;
    }

    private double weight(EmergencyType t) {
        if (t == EmergencyType.FUEL || t.unlockTier() > loadout.tier) return 0;
        double w = t.weight();
        if (t == EmergencyType.BIRD_STRIKE) w *= loadout.birdMul;
        if (t == EmergencyType.MECHANICAL) w *= loadout.mechMul;
        return w;
    }

    private List<AirPlane> waitingLandingPlanes() {
        List<AirPlane> out = new ArrayList<>();
        for (Runway r : airport.runways())
            for (ArrayDeque<AirPlane> q : r.landingQueues()) out.addAll(q);
        return out;
    }

    /** 테스트·데모용: 대기 착륙기 하나가 다음 step에 type 긴급을 선언하게 한다. 대기 착륙기가 없으면 false */
    public boolean forceEmergency(EmergencyType type) {
        List<AirPlane> w = waitingLandingPlanes();
        w.removeIf(p -> faults.containsKey(p.id()));
        if (w.isEmpty()) return false;
        faults.put(w.get(rand.nextInt(w.size())).id(), new Fault(type, tick + 1));
        return true;
    }

    /** 곧 긴급을 선언할 대기 착륙기들 (쌍안경용, 읽기 전용) */
    public Map<Integer, Fault> faults() { return Collections.unmodifiableMap(faults); }

    /** 쌍안경으로 결함기를 미리 표시: 선언 때 카운트다운 +3, 보너스 */
    public boolean markEarly(int planeId) {
        Fault f = faults.get(planeId);
        if (f == null || f.tagged) return false;
        f.tagged = true;
        return true;
    }

    /** 하이재킹 경보 카드가 남아 있으면 일반 이착륙 정지 */
    public boolean halted() {
        for (EmergencyCard c : handler.cards()) if (c.type() == EmergencyType.HIJACK) return true;
        return false;
    }

    public Incidents incidents() { return incidents; }

    /** 이번 근무의 이벤트 일정 전체 (브리핑 예보) */
    public List<ShiftEvents.Event> forecast() { return plan; }

    /** 지금 진행 중인 이벤트 */
    public List<ShiftEvents.Event> activeEvents() {
        List<ShiftEvents.Event> out = new ArrayList<>();
        for (ShiftEvents.Event e : plan) if (e.activeAt(tick)) out.add(e);
        return out;
    }

    /** 이번 step에 시작한 이벤트 */
    public List<ShiftEvents.Event> startedThisStep() {
        List<ShiftEvents.Event> out = new ArrayList<>();
        for (ShiftEvents.Event e : plan) if (e.start() == tick) out.add(e);
        return out;
    }

    /** VIP기 id (아직 없으면 −1) */
    public int vipId()       { return vipId; }
    public boolean isVip(int planeId) { return planeId == vipId; }
    /** VIP기가 너무 오래 기다려 감점됐는지 */
    public boolean vipLate() { return vipLate; }

    /** 불난 활주로에 소방차 출동 */
    public boolean dispatchTruck(int runway) { return incidents.dispatchTruck(runway); }

    /** 잔해 하나 치우기 (+2코인) */
    public boolean clickDebris(int runway, int index) {
        if (!incidents.clickDebris(runway, index)) return false;
        coins += 2;
        return true;
    }

    /** 긴급 카드를 활주로에 배정 (다음 틱 착륙) */
    public AssignResult assign(int planeId, int runwayIndex) {
        return handler.assign(planeId, runwayIndex, airport.runways().size(), incidents::closed);
    }

    /** 스트립(큐 선두 비행기)을 활주로에 예약 (다음 틱 직접 처리) */
    public AssignResult clearStrip(int planeId, int runwayIndex) {
        if (halted()) return AssignResult.HALTED;
        return handler.reserveStrip(planeId, runwayIndex, airport.runways(), incidents::closed);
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
