package pixeltower.game;

import pixeltower.model.*;
import pixeltower.policy.SchedulingPolicy;

import java.util.*;
import java.util.function.IntPredicate;

/**
 * 플레이어 조작을 공항에 전달하는 핸들러 (매 시간, 일반 처리보다 먼저 불린다).
 * - 긴급 보드: 선언된 착륙기는 카드가 되고, 활주로에 배정하면 다음 틱에 (접근 중인 비행기를 복행시키고) 착륙.
 *   배정 없이 카운트다운이 0이 되면 사고.
 * - 스트립 예약: 큐 선두 비행기를 활주로에 예약하면 다음 틱에 그 활주로에서 직접 처리.
 * 한 활주로에는 한 틱에 카드·스트립 합쳐 하나만.
 */
public final class PlayerEmergencyHandler implements EmergencyHandler {
    private final int declareAt;
    private int goAroundFuel = 2;
    private final List<EmergencyCard> cards = new ArrayList<>();
    private final List<EmergencyCard> cardsView = Collections.unmodifiableList(cards);
    private final List<AirPlane> crashed = new ArrayList<>();
    private final List<AirPlane> cleared = new ArrayList<>();
    private final List<AirPlane> declared = new ArrayList<>();
    private final List<EmergencyCard> crashedCards = new ArrayList<>();
    private final List<Landed> landed = new ArrayList<>();
    /** 다음 step에 강제로 긴급 선언시킬 대기 착륙기: id → (유형, 추가 틱, 쌍안경 표시) */
    private final Map<Integer, Forced> forced = new LinkedHashMap<>();
    private int grace;

    /** 이번 step에 착륙한 카드와 활주로 (착륙 직전 카운트다운 포함) */
    public record Landed(EmergencyCard card, int runway, int countdown) {}
    private record Forced(EmergencyType type, boolean tagged) {}
    /** 스트립 예약: 비행기 id → 활주로 인덱스 (예약 순) */
    private final Map<Integer, Integer> strips = new LinkedHashMap<>();

    public PlayerEmergencyHandler(int declareAt) { this.declareAt = declareAt; }

    @Override public int declareAt()     { return declareAt; }
    @Override public boolean everyStep() { return true; }

    public void setGoAroundFuel(int ticks) { goAroundFuel = ticks; }
    /** 연료 부족 외 유형 카드의 카운트다운 추가 틱 */
    public void setGrace(int ticks)        { grace = ticks; }

    /** 다음 step에 이 대기 착륙기를 type 긴급으로 선언시킨다 (그때 큐에 없으면 무시) */
    public void forceDeclare(int planeId, EmergencyType type, boolean tagged) { forced.put(planeId, new Forced(type, tagged)); }
    /** 직전 step에 사고 난 카드들 */
    public List<EmergencyCard> crashedCardsLastStep() { return Collections.unmodifiableList(crashedCards); }
    /** 직전 step에 착륙한 카드들 */
    public List<Landed> landedLastStep()              { return Collections.unmodifiableList(landed); }

    /** 카드 목록 (선언 순, 읽기 전용) */
    public List<EmergencyCard> cards()        { return cardsView; }
    /** 직전 step에 사고 난 비행기들 */
    public List<AirPlane> crashedLastStep()   { return Collections.unmodifiableList(crashed); }
    /** 직전 step에 스트립 예약으로 직접 처리된 비행기들 */
    public List<AirPlane> clearedLastStep()   { return Collections.unmodifiableList(cleared); }
    /** 직전 step에 긴급 선언되어 카드가 된 비행기들 */
    public List<AirPlane> declaredLastStep()  { return Collections.unmodifiableList(declared); }

    /** 비행기 id의 스트립 예약 활주로, 없으면 −1 */
    public int stripReservation(int planeId) { return strips.getOrDefault(planeId, -1); }
    public boolean isReserved(AirPlane p)    { return strips.containsKey(p.id()); }

    /** 이번 틱에 카드나 스트립이 이미 예약한 활주로인지 */
    public boolean runwayTaken(int runwayIndex) {
        if (strips.containsValue(runwayIndex)) return true;
        for (EmergencyCard c : cards) if (c.reservedRunway() == runwayIndex) return true;
        return false;
    }

    /** 카드를 활주로에 배정한다. 한 활주로에는 한 틱에 하나만 */
    public AssignResult assign(int planeId, int runwayIndex, int runwayCount) {
        return assign(planeId, runwayIndex, runwayCount, r -> false);
    }

    /** 카드 배정 (폐쇄된 활주로 거절, 기체 결함기는 R1만) */
    public AssignResult assign(int planeId, int runwayIndex, int runwayCount, IntPredicate closed) {
        EmergencyCard card = null;
        for (EmergencyCard c : cards) if (c.plane().id() == planeId) card = c;
        if (card == null) return AssignResult.NO_SUCH_CARD;
        if (card.reservedRunway() >= 0) return AssignResult.ALREADY_ASSIGNED;
        if (runwayIndex < 0 || runwayIndex >= runwayCount) return AssignResult.NO_SUCH_RUNWAY;
        if (card.type() == EmergencyType.MECHANICAL && runwayIndex != 0) return AssignResult.WRONG_RUNWAY;
        if (closed.test(runwayIndex)) return AssignResult.RUNWAY_CLOSED;
        if (runwayTaken(runwayIndex)) return AssignResult.RUNWAY_RESERVED;
        card.reserve(runwayIndex);
        return AssignResult.OK;
    }

    /** 큐 선두 비행기를 활주로에 예약한다 (다음 틱에 직접 처리) */
    public AssignResult reserveStrip(int planeId, int runwayIndex, List<Runway> runways, IntPredicate closed) {
        AirPlane p = head(runways, planeId);
        if (p == null) return AssignResult.NO_SUCH_PLANE;
        if (strips.containsKey(planeId)) return AssignResult.ALREADY_ASSIGNED;
        if (runwayIndex < 0 || runwayIndex >= runways.size()) return AssignResult.NO_SUCH_RUNWAY;
        if (p.isLanding() && !runways.get(runwayIndex).canLand()) return AssignResult.CANNOT_LAND_HERE;
        if (closed.test(runwayIndex)) return AssignResult.RUNWAY_CLOSED;
        if (runwayTaken(runwayIndex)) return AssignResult.RUNWAY_RESERVED;
        strips.put(planeId, runwayIndex);
        return AssignResult.OK;
    }

    /** id가 planeId인 큐 선두 비행기, 없으면 null */
    private static AirPlane head(List<Runway> runways, int planeId) {
        ArrayDeque<AirPlane> q = queueWithHead(runways, planeId);
        return q == null ? null : q.peek();
    }

    private static ArrayDeque<AirPlane> queueWithHead(List<Runway> runways, int planeId) {
        for (Runway r : runways) {
            for (ArrayDeque<AirPlane> q : r.landingQueues()) if (q.peek() != null && q.peek().id() == planeId) return q;
            AirPlane t = r.takeoffQueue().peek();
            if (t != null && t.id() == planeId) return r.takeoffQueue();
        }
        return null;
    }

    @Override
    public void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx) {
        crashed.clear();
        crashedCards.clear();
        cleared.clear();
        declared.clear();
        landed.clear();
        // ⓪ 강제 선언 (연료 부족 외 유형): 큐에서 빼 둔다. 같은 비행기의 스트립 예약은 ②에서 조용히 취소된다
        List<EmergencyCard> typed = new ArrayList<>();
        if (!forced.isEmpty())
            for (Runway r : runways)
                for (ArrayDeque<AirPlane> q : r.landingQueues())
                    for (Iterator<AirPlane> pit = q.iterator(); pit.hasNext(); ) {
                        AirPlane p = pit.next();
                        Forced f = forced.get(p.id());
                        if (f == null) continue;
                        pit.remove();
                        int cd = f.type().countdown() + grace + (f.tagged() ? 3 : 0);
                        typed.add(new EmergencyCard(p, f.type(), cd, f.tagged()));
                    }
        forced.clear();
        // ① 배정된 카드: 접근 중인 비행기를 복행시키고 긴급 착륙
        Iterator<EmergencyCard> it = cards.iterator();
        while (it.hasNext()) {
            EmergencyCard c = it.next();
            if (c.reservedRunway() < 0) continue;
            Runway r = runways.get(c.reservedRunway());
            landed.add(new Landed(c, c.reservedRunway(), c.countdown()));
            ctx.goAround(r, goAroundFuel);
            ctx.land(c.plane(), r);
            it.remove();
        }
        // ② 스트립 예약: 아직 선두면 직접 처리, 아니면 조용히 취소
        for (Map.Entry<Integer, Integer> e : strips.entrySet()) {
            ArrayDeque<AirPlane> q = queueWithHead(runways, e.getKey());
            if (q == null) continue;
            AirPlane p = q.peek();
            if (ctx.clear(runways.get(e.getValue()), q)) cleared.add(p);
        }
        strips.clear();
        // ③ 남은 카드: 카운트다운, 0이면 사고
        it = cards.iterator();
        while (it.hasNext()) {
            EmergencyCard c = it.next();
            c.plane().tick();
            c.tickOwn();
            if (c.countdown() == 0) {
                ctx.crash(c.plane());
                crashed.add(c.plane());
                crashedCards.add(c);
                it.remove();
            }
        }
        // ④ 이번에 선언된 착륙기 → 새 카드 (제한 시간은 이미 이번 시간에 줄었다)
        for (AirPlane p : emergencies) cards.add(new EmergencyCard(p));
        cards.addAll(typed);
        declared.addAll(emergencies);
    }
}
