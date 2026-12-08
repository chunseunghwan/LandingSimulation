package pixeltower.tower;

import java.util.*;

/**
 * 게임 모드 실시간 엔진 (요청서 v2). 화면은 매 프레임 update(초)를 부르고 그리기만 한다.
 * 직원을 고용하기 전에는 아무것도 자동으로 처리하지 않는다. 랜덤은 시드 하나에서.
 */
public final class Tower {
    private final Balance b;
    private final Career c;
    private Stats s;
    private final Random rand;
    private final List<Plane> planes = new ArrayList<>();
    private final List<Plane> planesView = Collections.unmodifiableList(planes);
    private final List<Runway> runways = new ArrayList<>();
    private final List<Runway> runwaysView = Collections.unmodifiableList(runways);
    private final List<TowerEvent> events = new ArrayList<>();
    final Incidents incidents;
    private double now, nextArrival, comboTimer, massCooldown, staffComboTimer, scrutiny;
    private int nextId = 1, arrivals, failures, combo, bestCombo, staffCombo;
    /** 직원이 손대지 않을 비행기 (플레이어가 선택 중) */
    private int reservedByPlayer = -1;

    public Tower(Balance b, Career c, long seed) {
        this.b = b;
        this.c = c;
        this.rand = new Random(seed ^ (c.day * 0x9E3779B97F4A7C15L));
        this.incidents = new Incidents(this, b, rand);
        refresh();
        nextArrival = drawInterval();
    }

    /** 능력치·시설이 바뀐 뒤: 수치를 다시 만들고 활주로 잠금·직원 배치를 갱신 */
    public void refresh() {
        s = Stats.of(b, c);
        for (int i = runways.size(); i < c.runways.size(); i++) runways.add(new Runway(i, c.runways.get(i)));
        int open = c.openRunways(b), staffLeft = c.staff;
        for (Runway r : runways) {
            r.locked = r.index >= open;
            r.staffed = !r.locked && staffLeft > 0;
            if (r.staffed) staffLeft--;
        }
    }

    // ---------------------------------------------------------------- 진행

    public void update(double dt) {
        now += dt;
        comboTimer = Math.max(0, comboTimer - dt);
        if (comboTimer == 0) combo = 0;
        staffComboTimer = Math.max(0, staffComboTimer - dt);
        if (staffComboTimer == 0) staffCombo = 0;
        scrutiny = Math.max(0, scrutiny - dt);
        massCooldown = Math.max(0, massCooldown - dt);
        nextArrival -= dt;
        while (nextArrival <= 0) {
            arrive();
            nextArrival += drawInterval();
        }
        for (Plane p : new ArrayList<>(planes)) updatePlane(p, dt);
        planes.removeIf(Plane::gone);
        incidents.update(dt);
        staff(dt);
    }

    private double drawInterval() {
        double j = b.arrivalJitter;
        return currentInterval() * (1 - j + 2 * j * rand.nextDouble()) / incidents.rateMul();
    }

    /** 지금 평균 도착 간격 (외신 보도 중이면 길어진다) */
    public double currentInterval() { return s.interval * (scrutiny > 0 ? b.scrutinyInterval : 1); }

    private void arrive() {
        arrivals++;
        PlaneType t = pickType();
        if (rand.nextDouble() < b.takeoffShare) { spawnTakeoff(t); return; }
        double fuel = b.fuelTime * (1 - b.fuelJitter + 2 * b.fuelJitter * rand.nextDouble()) + s.fuelAdd;
        if (t == PlaneType.CARGO) fuel *= b.cargoFuelMul;
        if (rand.nextDouble() < s.lowFuelChance) fuel = b.lowFuelTime;
        Plane p = spawnLanding(t, fuel);
        incidents.onArrival(p);
        incidents.maybeFault(p);
    }

    private PlaneType pickType() {
        double x = rand.nextDouble();
        if (x < s.cargoShare) return PlaneType.CARGO;
        x -= s.cargoShare;
        if (x < s.largeShare) return PlaneType.LARGE;
        x -= s.largeShare;
        return x < b.mediumShare ? PlaneType.MEDIUM : PlaneType.SMALL;
    }

    /** 착륙기 하나를 진입 상태로 (테스트·데모도 사용) */
    public Plane spawnLanding(PlaneType type, double fuel) {
        Plane p = new Plane(nextId++, true, type, now);
        p.fuel = fuel;
        p.state = Plane.State.INBOUND;
        p.stateLength = s.inboundTime;
        p.slot = freeSlot(true);
        planes.add(p);
        checkEmergency(p);
        return p;
    }

    /** 이륙기 하나를 게이트에 */
    public Plane spawnTakeoff(PlaneType type) {
        Plane p = new Plane(nextId++, false, type, now);
        p.state = Plane.State.PARKED;
        p.readyAt = now;
        p.slot = freeSlot(false);
        planes.add(p);
        return p;
    }

    private int freeSlot(boolean landing) {
        Set<Integer> used = new HashSet<>();
        for (Plane p : planes) if (p.landing == landing && p.waiting()) used.add(p.slot);
        int i = 0;
        while (used.contains(i)) i++;
        return i;
    }

    private void updatePlane(Plane p, double dt) {
        switch (p.state) {
            case INBOUND, HOLDING -> {
                p.fuel -= dt;
                if (p.state == Plane.State.INBOUND) {
                    p.stateTime += dt;
                    if (p.stateTime >= p.stateLength) { p.state = Plane.State.HOLDING; p.readyAt = now; }
                }
                checkEmergency(p);
                if (p.fuel <= 0) fail(p, Plane.State.DIVERTED, b.repDivert, TowerEvent.Kind.DIVERTED);
            }
            case PARKED -> {
                p.waited += dt;
                if (p.waited > s.takeoffMaxWait) fail(p, Plane.State.CANCELLED, b.repCancel, TowerEvent.Kind.CANCELLED);
            }
            case USING -> {
                p.stateTime += dt;
                if (p.stateTime >= p.stateLength) complete(p);
            }
            default -> { }
        }
    }

    private void checkEmergency(Plane p) {
        if (p.emergency || !p.landing || p.fuel > s.emergencyAt) return;
        p.emergency = true;
        p.fuel += s.grace;
        events.add(TowerEvent.of(TowerEvent.Kind.EMERGENCY, p.id, -1));
    }

    /** 결함 선언: 남은 시간을 줄이고 긴급으로 */
    void declareFault(Plane p, EmergencyKind k) {
        p.fault = new Fault(k);
        p.fuel = Math.min(p.fuel, k.countdown()) + s.grace;
        p.emergency = true;
        events.add(new TowerEvent(TowerEvent.Kind.EMERGENCY, p.id, -1, 0, 0, false, false, 0, k.nameKo()));
    }

    private void fail(Plane p, Plane.State state, int repBase, TowerEvent.Kind kind) {
        p.state = state;
        failures++;
        breakCombo();
        int rep = loseRep(repBase);
        accident();
        events.add(new TowerEvent(kind, p.id, -1, 0, rep, false, false, 0, ""));
    }

    /** 사고 기록: 언론 통제가 남았으면 지우고, 아니면 무사고 연속이 끊기고 국제 공항부터는 외신 보도 */
    private void accident() {
        if (s.press > c.pressUsed) {
            c.pressUsed++;
            events.add(TowerEvent.text(TowerEvent.Kind.HUSHED, "언론 통제"));
            return;
        }
        c.dayAccidents++;
        c.cleanStreak = 0;
        if (b.foreignLossMul[c.tier] > 1) {
            boolean fresh = scrutiny <= 0;
            scrutiny = b.scrutinyTime;
            if (fresh) events.add(TowerEvent.text(TowerEvent.Kind.SCRUTINY, "외신 보도"));
        }
    }

    // ---------------------------------------------------------------- 평판

    private int loseRep(int base) {
        if (s.insurance > c.insuranceUsed) {
            c.insuranceUsed++;
            events.add(TowerEvent.text(TowerEvent.Kind.INSURED, "안전 보험"));
            return 0;
        }
        return applyRep(-(int) Math.round(base * b.tierRepMul[c.tier] * b.foreignLossMul[c.tier]));
    }

    private int gainRep(int base) {
        double v = base * b.tierRepMul[c.tier] * (1 + b.terminalRep * c.terminal + b.dutyFreeRep * c.dutyFree);
        return applyRep((int) Math.round(v));
    }

    private int applyRep(int delta) {
        int from = c.tier;
        Career.RepChange r = c.addRep(b, delta);
        if (r.demoted()) {
            refresh();
            events.add(TowerEvent.text(TowerEvent.Kind.DEMOTED, b.tierNames[c.tier] + "|" + b.tierNames[from]));
        }
        return r.applied();
    }

    // ---------------------------------------------------------------- 배정

    /** 이 활주로를 이 비행기에 쓸 수 있는지 (빈지는 따로): 폐쇄가 아니면 true */
    public boolean usable(Plane p, int runway) {
        return runway >= 0 && runway < runways.size() && !runways.get(runway).closed();
    }

    public boolean runwayFree(int runway) { return runways.get(runway).occupant == null; }

    /** 플레이어 배정 */
    public AssignResult assign(int planeId, int runway) {
        Plane p = plane(planeId);
        if (p == null || !p.waiting()) return AssignResult.NOT_WAITING;
        if (runway < 0 || runway >= runways.size() || runways.get(runway).closed()) return AssignResult.CLOSED;
        Runway r = runways.get(runway);
        if (r.occupant != null) {
            breakCombo();
            if (p.landing) p.fuel -= s.goAroundLoss;
            int rep = loseRep(b.repMistake);
            events.add(new TowerEvent(TowerEvent.Kind.MISTAKE, p.id, runway, 0, rep, true, false, 0, ""));
            accident();
            if (p.landing && p.fuel <= 0) fail(p, Plane.State.DIVERTED, 0, TowerEvent.Kind.DIVERTED);
            return AssignResult.MISTAKE;
        }
        start(p, r, false);
        return AssignResult.OK;
    }

    /**
     * 클릭 한 번 배정: 이 비행기가 쓸 수 있는 빈 활주로 중 가장 알맞은 곳으로 보낸다.
     * 고속 활주로 먼저, 같으면 직원 없는 활주로, 그다음 가장 오래 쉰 활주로. 없으면 NO_RUNWAY (벌점 없음).
     */
    public AssignResult autoAssign(int planeId) {
        Plane p = plane(planeId);
        if (p == null || !p.waiting()) return AssignResult.NOT_WAITING;
        int r = bestRunway(p);
        if (r < 0) return AssignResult.NO_RUNWAY;
        return assign(planeId, r);
    }

    /** 자동 배정이 고를 활주로, 없으면 −1 */
    public int bestRunway(Plane p) {
        Runway best = null;
        for (Runway r : runways) {
            if (!usable(p, r.index) || r.occupant != null) continue;
            if (best == null || better(p, r, best)) best = r;
        }
        return best == null ? -1 : best.index;
    }

    private boolean better(Plane p, Runway a, Runway x) {
        if (a.fast != x.fast) return a.fast;
        if (a.staffed != x.staffed) return !a.staffed;
        if (a.lastUsed != x.lastUsed) return a.lastUsed < x.lastUsed;
        return a.index < x.index;
    }

    private void start(Plane p, Runway r, boolean staff) {
        p.staffHandled = staff;
        p.perfectStart = !staff && now - p.readyAt <= b.perfectTime;
        p.state = Plane.State.USING;
        p.startedAt = now;
        p.runway = r.index;
        p.stateTime = 0;
        p.stateLength = (s.runwayTime + incidents.runwayPenalty()) * (r.fast ? b.fastRunwayTime : 1);
        r.occupant = p;
        r.staffWait = 0;
    }

    private void complete(Plane p) {
        Runway r = runways.get(p.runway);
        if (r.occupant == p) r.occupant = null;
        r.lastUsed = now;
        p.state = Plane.State.DONE;
        reward(p, r.index, !p.staffHandled, p.perfectStart);
        incidents.onLanded(p, r);
    }

    private void reward(Plane p, int runway, boolean manual, boolean perfect) {
        double mul = 1;
        if (manual) {
            combo = comboTimer > 0 ? combo + 1 : 1;
            bestCombo = Math.max(bestCombo, combo);
            comboTimer = s.comboWindow;
            mul = Math.min(s.comboCap, 1 + b.comboStep * (combo - 1));
        } else {                                       // 직원 콤보 (따로, 상한은 복지)
            staffCombo = staffComboTimer > 0 ? staffCombo + 1 : 1;
            staffComboTimer = s.comboWindow;
            mul = staffComboMultiplier();
        }
        double tierGold = b.tierGoldMul[c.tier];
        double g = p.type.gold(b) * tierGold * s.goldMul * mul;
        if (c.night(b)) g *= 1 + s.nightMul;
        if (perfect) g += b.perfectBonus * tierGold;
        boolean rescue = p.emergency;
        if (rescue) g += b.rescueGold * s.rescueMul * tierGold;
        g += incidents.bonus(p);
        g *= c.cleanGoldMul(b);
        if (scrutiny > 0) g *= b.scrutinyGold;
        int gold = (int) Math.round(g);
        c.gold += gold;
        c.dayProcessed++;
        c.totalHandled++;
        int rep = gainRep((rescue ? b.repRescue : b.repNormal) + incidents.repBonus(p));
        events.add(new TowerEvent(rescue ? TowerEvent.Kind.RESCUED : TowerEvent.Kind.HANDLED, p.id, runway, gold, rep,
                manual, perfect, manual ? combo : 0, p.fault != null ? p.fault.kind.nameKo() : ""));
    }

    private void breakCombo() { combo = 0; comboTimer = 0; staffCombo = 0; staffComboTimer = 0; }

    // ---------------------------------------------------------------- 직원

    /** 직원: 빈 직원 활주로마다 반응 시간 뒤 알고리즘이 고른 비행기를 처리 */
    private void staff(double dt) {
        List<Runway> ready = new ArrayList<>();
        for (Runway r : runways) {
            if (!r.staffed || r.closed() || r.occupant != null) { r.staffWait = 0; continue; }
            r.staffWait += dt;
            if (r.staffWait >= s.staffDelay) ready.add(r);
        }
        if (ready.isEmpty()) return;
        if (s.algorithm >= 1) ready.sort(Comparator.comparingDouble(r -> r.lastUsed));     // LRU: 가장 오래 쉰 활주로부터
        for (Runway r : ready) {
            Plane p = staffPick(r);
            if (p != null) start(p, r, true);
        }
    }

    private Plane staffPick(Runway r) {
        Plane best = null;
        for (Plane p : planes) {
            if (p.id == reservedByPlayer) continue;
            if (p.state != Plane.State.HOLDING && p.state != Plane.State.PARKED) continue;
            if (best == null || staffBefore(p, best)) best = p;
        }
        return best;
    }

    /** 알고리즘 0·1: 먼저 온 순서 (FIFO). 2: 긴급 먼저, 그다음 실패까지 남은 시간(연료·대기)이 짧은 순 */
    private boolean staffBefore(Plane a, Plane x) {
        if (s.algorithm >= 2) {
            if (a.emergency != x.emergency) return a.emergency;
            double ta = timeLeft(a), tx = timeLeft(x);
            if (ta != tx) return ta < tx;
        }
        return a.arrivedAt < x.arrivedAt || (a.arrivedAt == x.arrivedAt && a.id < x.id);
    }

    /** 회항·결항까지 남은 시간 */
    public double timeLeft(Plane p) { return p.landing ? p.fuel : s.takeoffMaxWait - p.waited; }

    /** 플레이어가 선택한 비행기 (직원이 가져가지 않게), 없으면 −1 */
    public void reserve(int planeId) { reservedByPlayer = planeId; }

    // ---------------------------------------------------------------- 일괄 관제

    public boolean massReady() {
        return s.massLevel > 0 && massCooldown <= 0 && c.massUsed < massUsesPerDay();
    }

    public int massUsesPerDay() { return s.massLevel == 0 ? 0 : b.massUses[s.massLevel - 1]; }
    public double massCooldown() { return massCooldown; }
    public double massCooldownTotal() { return s.massLevel == 0 ? 1 : b.massCooldown[s.massLevel - 1]; }

    /** 일괄 관제: 대기 중인 모든 비행기를 즉시 처리 (활주로 무시). 처리한 대수, 못 쓰면 −1 */
    public int massClearance() {
        if (!massReady()) return -1;
        c.massUsed++;
        massCooldown = massCooldownTotal();
        int n = 0;
        for (Plane p : new ArrayList<>(planes)) {
            if (!p.waiting()) continue;
            p.state = Plane.State.DONE;
            p.massHandled = true;
            reward(p, -1, true, false);
            n++;
        }
        planes.removeIf(Plane::gone);
        events.add(new TowerEvent(TowerEvent.Kind.MASS_CLEARANCE, -1, -1, 0, 0, true, false, combo, Integer.toString(n)));
        return n;
    }

    // ---------------------------------------------------------------- 사고 조작

    void emit(TowerEvent e) { events.add(e); }

    /** 불난 활주로에 소방차 출동 (클릭) */
    public boolean dispatchTruck(int runway) { return incidents.dispatchTruck(runway); }

    /** 잔해 하나 치우기 (클릭): 골드 조금 */
    public boolean clearDebris(int runway) {
        if (!incidents.clearDebris(runway)) return false;
        int g = (int) Math.round(2 * b.tierGoldMul[c.tier]);
        c.gold += g;
        events.add(new TowerEvent(TowerEvent.Kind.DEBRIS, -1, runway, g, 0, true, false, 0, "clear"));
        return true;
    }

    // ---------------------------------------------------------------- 조회

    public Plane plane(int id) {
        for (Plane p : planes) if (p.id == id) return p;
        return null;
    }

    public List<TowerEvent> drainEvents() {
        List<TowerEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    public List<Plane> planes()      { return planesView; }
    public List<Runway> runways()    { return runwaysView; }
    public Runway runway(int i)      { return runways.get(i); }
    public Career career()           { return c; }
    public Balance balance()         { return b; }
    public Stats stats()             { return s; }
    public Incidents incidents()     { return incidents; }
    public double now()              { return now; }
    public int arrivals()            { return arrivals; }
    public int failures()            { return failures; }
    public int combo()               { return combo; }
    public int bestCombo()           { return bestCombo; }
    /** 콤보 남은 시간 0..1 */
    public double comboLeft()        { return combo == 0 ? 0 : comboTimer / s.comboWindow; }
    public double comboMultiplier()  { return combo == 0 ? 1 : Math.min(s.comboCap, 1 + b.comboStep * (combo - 1)); }
    public int staffCombo()          { return staffCombo; }
    public double staffComboMultiplier() {
        return staffCombo == 0 ? 1 : Math.min(s.staffComboCap, 1 + b.comboStep * (staffCombo - 1));
    }
    /** 외신 보도 남은 시간 (0이면 없음) */
    public double scrutiny()         { return scrutiny; }
}
