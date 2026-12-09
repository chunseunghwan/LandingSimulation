package pixeltower.tower;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 긴급 유형·사고·이벤트 (기존 명세 §3.3·§3.5를 날짜 진행에 맞게 이식).
 * 엔진 화재 착륙 → 활주로 화재 (소방차 클릭으로 빨리 끔), 조류 충돌 → 잔해 (클릭으로 치움),
 * 응급 환자 → 빨리 내릴수록 보너스, 기체 결함 → 긴 카운트다운.
 * 이벤트: 러시(도착 증가), 안개(점유 시간 증가), 측풍(활주로 하나 폐쇄), VIP(빨리 처리하면 보너스).
 */
public final class Incidents {
    public enum Kind {
        RUSH("러시아워 : 비행기량 증가", 1, 3), FOG("안개 : 비행기 이동속도 감소", 1, 2), CROSSWIND("측풍", 1, 2), VIP("VIP기 : 기회입니다",2, 1.5);
        private final String nameKo;
        private final int unlockTier;
        private final double weight;
        Kind(String n, int t, double w) { nameKo = n; unlockTier = t; weight = w; }
        public String nameKo()  { return nameKo; }
        public int unlockTier() { return unlockTier; }
    }

    /** 진행 중인 이벤트 (VIP는 대상 비행기가 정해지면 끝) */
    public static final class Active {
        final Kind kind;
        double left;
        final double length;
        Active(Kind k, double len) { kind = k; left = len; length = len; }
        public Kind kind()     { return kind; }
        public double left()   { return left; }
        public double length() { return length; }
    }

    private final Tower t;
    private final Balance b;
    private final Random rand;
    private final List<Active> active = new ArrayList<>();
    private double nextEvent;
    private int vipId = -1;
    private boolean vipPending, vipLate;

    Incidents(Tower t, Balance b, Random rand) {
        this.t = t;
        this.b = b;
        this.rand = rand;
        nextEvent = gap();
    }

    private double gap() { return b.eventGapMin + (b.eventGapMax - b.eventGapMin) * rand.nextDouble(); }

    private boolean on(Kind k) {
        for (Active a : active) if (a.kind == k) return true;
        return false;
    }

    double rateMul()       { return on(Kind.RUSH) ? b.rushMul : 1; }
    double runwayPenalty() { return on(Kind.FOG) ? t.stats().fogPenalty : 0; }
    public boolean foggy() { return on(Kind.FOG); }

    // ---------------------------------------------------------------- 결함

    /** 도착한 착륙기에 확률로 결함 (등급에서 열린 유형만, 능력치가 비중을 줄임) */
    public void maybeFault(Plane p) {
        if (!p.landing || rand.nextDouble() >= b.faultChance) return;
        EmergencyKind k = pick();
        if (k != null) declare(p, k);
    }

    private double weight(EmergencyKind k) {
        if (k.unlockTier() > t.career().tier) return 0;
        double w = k.weight();
        if (k == EmergencyKind.BIRD_STRIKE) w *= t.stats().birdMul;
        if (k == EmergencyKind.MECHANICAL) w *= t.stats().mechMul;
        return w;
    }

    private EmergencyKind pick() {
        double total = 0;
        for (EmergencyKind k : EmergencyKind.values()) total += weight(k);
        if (total <= 0) return null;
        double x = rand.nextDouble() * total;
        for (EmergencyKind k : EmergencyKind.values()) {
            x -= weight(k);
            if (x < 0 && weight(k) > 0) return k;
        }
        return null;
    }

    /** 결함 선언 (테스트·데모도 사용) */
    public void declare(Plane p, EmergencyKind k) { t.declareFault(p, k); }

    /** 착륙 직후: 화재·잔해 */
    void onLanded(Plane p, Runway r) {
        if (p.fault == null) return;
        switch (p.fault.kind) {
            case ENGINE_FIRE -> {
                r.fire = t.stats().fireClose;
                t.emit(TowerEvent.of(TowerEvent.Kind.FIRE, p.id, r.index));
            }
            case BIRD_STRIKE -> {
                r.debris = 2 + rand.nextInt(2);
                r.debrisTimer = t.stats().debrisClear;
                t.emit(TowerEvent.of(TowerEvent.Kind.DEBRIS, p.id, r.index));
            }
            default -> { }
        }
    }

    /** 처리 보너스 골드 (등급 배율 전): 응급 환자 = 남은 시간 비례, VIP = 시간 안에 처리 */
    double bonus(Plane p) {
        double g = 0;
        if (p.fault != null && p.fault.kind == EmergencyKind.MEDICAL) g += b.medicalBonusPerSecond * Math.max(0, p.fuel);
        if (p.id == vipId && p.startedAt - p.readyAt <= b.vipWindow) g += t.stats().vipBonus;
        return g * b.tierGoldMul[t.career().tier];
    }

    /** 처리 보너스 평판 (등급 배율 전): VIP를 시간 안에 처리 */
    int repBonus(Plane p) {
        return p.id == vipId && p.startedAt - p.readyAt <= b.vipWindow ? b.vipRep : 0;
    }

    boolean dispatchTruck(int runway) {
        Runway r = t.runway(runway);
        if (r.fire <= 0 || r.truck) return false;
        r.truck = true;
        r.truckLeft = t.stats().truckTime;
        t.emit(TowerEvent.of(TowerEvent.Kind.TRUCK, -1, runway));
        return true;
    }

    boolean clearDebris(int runway) {
        Runway r = t.runway(runway);
        if (r.debris <= 0) return false;
        r.debris--;
        return true;
    }

    // ---------------------------------------------------------------- 이벤트

    /** 이벤트 시작 (테스트·데모도 사용) */
    public void start(Kind k, double length) {
        active.add(new Active(k, length));
        String text = k.nameKo();
        if (k == Kind.CROSSWIND) {
            List<Runway> open = new ArrayList<>();
            for (Runway r : t.runways()) if (!r.closed()) open.add(r);
            if (!open.isEmpty() && rand.nextDouble() < t.stats().windChance) {
                Runway r = open.get(rand.nextInt(open.size()));
                r.wind = length;
                text += ": R" + (r.index + 1) + " 폐쇄";
            } else text += ": 방풍 설비가 막았다";
        }
        if (k == Kind.VIP) { vipPending = true; vipLate = false; }
        t.emit(TowerEvent.text(TowerEvent.Kind.EVENT_START, text));
    }

    /** 착륙기 도착: VIP 대기 중이면 이 비행기가 VIP */
    void onArrival(Plane p) {
        if (vipPending && p.landing) { vipId = p.id; vipPending = false; }
    }

    public boolean isVip(int planeId) { return planeId == vipId; }
    public int vipId()                { return vipId; }

    void update(double dt) {
        for (Runway r : t.runways()) {
            if (r.fire > 0) {
                if (r.truck) {
                    r.truckLeft -= dt;
                    if (r.truckLeft <= 0) { r.fire = 0; r.truck = false; }
                } else r.fire = Math.max(0, r.fire - dt);
            }
            if (r.debris > 0) {
                r.debrisTimer -= dt;
                if (r.debrisTimer <= 0) r.debris = 0;
            }
            r.wind = Math.max(0, r.wind - dt);
        }
        for (Active a : active) a.left -= dt;
        active.removeIf(a -> a.left <= 0 && a.kind != Kind.VIP || (a.kind == Kind.VIP && !vipPending && a.left <= 0));
        Plane vip = vipId >= 0 ? t.plane(vipId) : null;
        if (vip != null && vip.waiting() && !vipLate && vip.state != Plane.State.INBOUND && t.now() - vip.readyAt > b.vipWindow) {
            vipLate = true;
            t.emit(TowerEvent.of(TowerEvent.Kind.VIP_LATE, vipId, -1));
        }
        nextEvent -= dt;
        if (nextEvent <= 0) {
            nextEvent = gap();
            Kind k = pickEvent();
            if (k != null) start(k, switch (k) {
                case RUSH -> b.rushLength;
                case FOG -> b.fogLength;
                case CROSSWIND -> b.windLength;
                case VIP -> 1;
            });
        }
    }

    private Kind pickEvent() {
        double total = 0;
        for (Kind k : Kind.values()) total += eventWeight(k);
        if (total <= 0) return null;
        double x = rand.nextDouble() * total;
        for (Kind k : Kind.values()) {
            x -= eventWeight(k);
            if (x < 0 && eventWeight(k) > 0) return k;
        }
        return null;
    }

    private double eventWeight(Kind k) {
        if (k.unlockTier > t.career().tier || on(k)) return 0;
        return k == Kind.VIP ? k.weight * t.stats().vipMul : k.weight;
    }

    public List<Active> active() { return Collections.unmodifiableList(active); }
}
