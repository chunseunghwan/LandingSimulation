package pixeltower.game;

import pixeltower.model.*;
import pixeltower.policy.SchedulingPolicy;

import java.util.*;

/**
 * 플레이어가 조작하는 긴급 보드. 선언된 착륙기는 카드가 되고, 플레이어가 활주로에 배정하면
 * 다음 틱에 (접근 중인 비행기를 복행시키고) 착륙한다. 배정 없이 카운트다운이 0이 되면 사고.
 */
public final class PlayerEmergencyHandler implements EmergencyHandler {
    private final int declareAt;
    private final List<EmergencyCard> cards = new ArrayList<>();
    private final List<EmergencyCard> cardsView = Collections.unmodifiableList(cards);
    private final List<AirPlane> crashed = new ArrayList<>();

    public PlayerEmergencyHandler(int declareAt) { this.declareAt = declareAt; }

    @Override public int declareAt()     { return declareAt; }
    @Override public boolean everyStep() { return true; }

    /** 카드 목록 (선언 순, 읽기 전용) */
    public List<EmergencyCard> cards()        { return cardsView; }
    /** 직전 step에 사고 난 비행기들 */
    public List<AirPlane> crashedLastStep()   { return Collections.unmodifiableList(crashed); }

    /** 카드를 활주로에 배정한다. 한 활주로에는 한 틱에 카드 하나만 */
    public AssignResult assign(int planeId, int runwayIndex, int runwayCount) {
        EmergencyCard card = null;
        for (EmergencyCard c : cards) if (c.plane().id() == planeId) card = c;
        if (card == null) return AssignResult.NO_SUCH_CARD;
        if (card.reservedRunway() >= 0) return AssignResult.ALREADY_ASSIGNED;
        if (runwayIndex < 0 || runwayIndex >= runwayCount) return AssignResult.NO_SUCH_RUNWAY;
        for (EmergencyCard c : cards) if (c.reservedRunway() == runwayIndex) return AssignResult.RUNWAY_RESERVED;
        card.reserve(runwayIndex);
        return AssignResult.OK;
    }

    @Override
    public void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx) {
        crashed.clear();
        // ① 배정된 카드: 접근 중인 비행기를 복행시키고 긴급 착륙
        Iterator<EmergencyCard> it = cards.iterator();
        while (it.hasNext()) {
            EmergencyCard c = it.next();
            if (c.reservedRunway() < 0) continue;
            Runway r = runways.get(c.reservedRunway());
            ctx.goAround(r);
            ctx.land(c.plane(), r);
            it.remove();
        }
        // ② 남은 카드: 카운트다운, 0이면 사고
        it = cards.iterator();
        while (it.hasNext()) {
            EmergencyCard c = it.next();
            c.plane().tick();
            if (c.countdown() == 0) {
                ctx.crash(c.plane());
                crashed.add(c.plane());
                it.remove();
            }
        }
        // ③ 이번에 선언된 착륙기 → 새 카드 (제한 시간은 이미 이번 시간에 줄었다)
        for (AirPlane p : emergencies) cards.add(new EmergencyCard(p));
    }
}
