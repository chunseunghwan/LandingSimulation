package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ShiftTest {

    @Test
    void sameSeedSameShift() {
        Shift a = new Shift(GameRules.base(), 7), b = new Shift(GameRules.base(), 7);
        for (int i = 0; i < 480; i++) {
            a.step();
            b.step();
            assertEquals(a.cards().size(), b.cards().size(), "tick " + i);
            assertEquals(a.over(), b.over());
        }
        assertEquals(a.coins(), b.coins());
        assertEquals(a.landed(), b.landed());
        assertEquals(a.tookOff(), b.tookOff());
        assertEquals(a.tick(), b.tick());
    }

    @Test
    void accidentEndsShiftWithText() {
        Shift s = new Shift(GameRules.base(), 1);
        while (!s.over()) s.step();
        assertTrue(s.gameOver());
        assertFalse(s.finished());
        String text = s.accident().orElseThrow().text();
        assertTrue(text.matches("\\d\\d:\\d\\d [A-Z0-9]{2}\\d{3} (연료 부족|엔진 화재), 미배정"), text);
        assertEquals(s.clock(), s.accident().get().clock());
        int t = s.tick();
        s.step();
        assertEquals(t, s.tick());
    }

    @Test
    void shiftEndsWithPendingCardsWithoutAccident() {
        GameRules b = GameRules.base();
        GameRules r = new GameRules(3, b.tickSeconds(), b.declareAt(), 3.0, b.takeoffRate(), b.minLimit(),
                b.maxLimit(), 1.0, 9, 9, b.emergencyBonus(), b.startHour());
        Shift s = new Shift(r, 3);
        for (int i = 0; i < 3; i++) s.step();
        assertFalse(s.cards().isEmpty(), "남은 카드가 있는 상황이어야 한다");
        assertTrue(s.finished());
        assertFalse(s.gameOver());
        assertTrue(s.over());
        assertTrue(s.accident().isEmpty());
        s.step();
        assertEquals(3, s.tick());
    }

    @Test
    void coinsFollowScoreEvents() {
        Shift s = new Shift(GameRules.base(), 11);
        int seenEmergency = 0;
        while (!s.over()) {
            ShiftBalanceTest.instantBot(s);
            int before = s.coins();
            s.step();
            int sum = 0;
            for (ScoreEvent e : s.scoreEvents()) {
                sum += e.coins();
                if (e.movement().kind() == Movement.Kind.EMERGENCY_LAND) seenEmergency++;
                if (e.movement().kind() == Movement.Kind.GO_AROUND) assertEquals(0, e.coins());
            }
            assertEquals(sum, s.coins() - before, "tick " + s.tick());
            assertEquals(s.movements().size(), s.scoreEvents().size());
        }
        assertTrue(seenEmergency > 0);
        assertEquals(seenEmergency, s.emergenciesHandled());
    }

    /** 다음 틱에 처리될 보드의 첫 착륙 스트립 (없으면 null) */
    static Strip firstLanding(Shift s) {
        for (Strip st : s.board().landing()) if (st.reservedRunway() < 0) return st;
        return null;
    }

    static Shift stepUntilLandingStrip(long seed) {
        Shift s = new Shift(GameRules.base(), seed);
        while (firstLanding(s) == null || firstLanding(s).waited() > 0) s.step();
        return s;
    }

    @Test
    void manualClearLandsNextStepAndPaysDouble() {
        Shift s = stepUntilLandingStrip(5);
        Strip st = firstLanding(s);
        int id = st.plane().id();
        assertEquals(AssignResult.OK, s.clearStrip(id, 1));
        assertEquals(1, s.board().landing().stream().filter(x -> x.plane().id() == id).findFirst().orElseThrow().reservedRunway());
        s.step();
        ScoreEvent e = s.scoreEvents().stream().filter(x -> x.movement().plane().id() == id).findFirst().orElseThrow();
        assertEquals(new Movement(1, st.plane(), Movement.Kind.LAND), e.movement());
        assertTrue(e.manual());
        assertTrue(e.perfect());
        int base = PlaneType.of(id).payout();
        assertEquals(Math.round(base * 2 * 1.1) + Math.round(10 * 1.1), e.coins());
        assertEquals(1, s.manualCount());
        assertEquals(1, s.perfectCount());
    }

    @Test
    void clearOfPlaneNoLongerHeadIsRejected() {
        Shift s = new Shift(GameRules.base(), 5);
        AirPlane behind = null;
        while (behind == null) {
            s.step();
            for (Runway r : s.airport().runways())
                for (ArrayDeque<AirPlane> q : r.landingQueues())
                    if (q.size() >= 2) behind = new ArrayList<>(q).get(1);
        }
        assertEquals(AssignResult.NO_SUCH_PLANE, s.clearStrip(behind.id(), 0));
        assertEquals(AssignResult.NO_SUCH_PLANE, s.clearStrip(999_999, 0));
    }

    @Test
    void reservedPlaneIsNotTakenByAuto() {
        Shift s = new Shift(GameRules.base(), 9);
        Strip oldest = null;
        while (oldest == null) {      // 다음 틱이면 자동 관제가 처리할 만큼 기다린 착륙기
            s.step();
            for (Strip st : s.board().landing()) if (st.waited() >= 3) oldest = st;
        }
        int id = oldest.plane().id();
        int target = -1;
        for (int r = 0; r < 2 && target < 0; r++) if (s.clearStrip(id, r) == AssignResult.OK) target = r;
        assertTrue(target >= 0);
        s.step();
        int t = target;
        assertTrue(s.movements().stream().anyMatch(m -> m.plane().id() == id && m.runwayIndex() == t));
        assertTrue(s.scoreEvents().stream().anyMatch(e -> e.movement().plane().id() == id && e.manual()));
    }

    @Test
    void stripToTakeoffOnlyRunwayRejected() {
        Shift s = stepUntilLandingStrip(3);
        int id = firstLanding(s).plane().id();
        assertEquals(AssignResult.CANNOT_LAND_HERE, s.clearStrip(id, 2));
        assertEquals(AssignResult.NO_SUCH_RUNWAY, s.clearStrip(id, 3));
        assertEquals(AssignResult.OK, s.clearStrip(id, 0));
        assertEquals(AssignResult.ALREADY_ASSIGNED, s.clearStrip(id, 1));
    }

    @Test
    void secondStripSameRunwayRejected() {
        Shift s = new Shift(GameRules.base(), 4);
        while (s.board().takeoff().size() < 2) s.step();
        int a = s.board().takeoff().get(0).plane().id(), b = s.board().takeoff().get(1).plane().id();
        assertEquals(AssignResult.OK, s.clearStrip(a, 2));
        assertEquals(AssignResult.RUNWAY_RESERVED, s.clearStrip(b, 2));
    }

    @Test
    void goAroundBreaksCombo() {
        boolean seen = false;
        for (long seed = 1; seed <= 30 && !seen; seed++) {
            Shift s = new Shift(GameRules.base(), seed);
            while (!s.over() && !seen) {
                for (Strip st : s.board().takeoff()) s.clearStrip(st.plane().id(), 2);
                boolean approach = !s.airport().runways().get(0).landingQueues().stream().allMatch(ArrayDeque::isEmpty);
                int comboBefore = s.scoring().combo();
                boolean assigned = false;
                if (approach && comboBefore >= 2)
                    for (EmergencyCard c : s.cards())
                        if (c.reservedRunway() < 0 && s.assign(c.plane().id(), 0) == AssignResult.OK) { assigned = true; break; }
                s.step();
                if (assigned && s.movements().stream().anyMatch(m -> m.kind() == Movement.Kind.GO_AROUND)) {
                    ScoreEvent em = s.scoreEvents().stream()
                            .filter(e -> e.movement().kind() == Movement.Kind.EMERGENCY_LAND).findFirst().orElseThrow();
                    assertEquals(1, em.combo(), "복행으로 끊긴 뒤 긴급 착륙 1");
                    seen = true;
                }
            }
        }
        assertTrue(seen, "복행 상황이 한 번은 나와야 한다");
    }

    @Test
    void sameSeedSameInputsSameShift() {
        Shift a = new Shift(GameRules.base(), 21), b = new Shift(GameRules.base(), 21);
        while (!a.over()) {
            for (Shift s : List.of(a, b)) {
                ShiftBalanceTest.instantBot(s);
                Strip st = firstLanding(s);
                if (st != null) s.clearStrip(st.plane().id(), 0);
                s.step();
            }
            assertEquals(a.coins(), b.coins());
        }
        assertEquals(a.manualCount(), b.manualCount());
        assertTrue(a.manualCount() > 0);
    }
}
