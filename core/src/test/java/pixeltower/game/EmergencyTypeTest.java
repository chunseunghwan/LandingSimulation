package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.Movement;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyTypeTest {

    /** 대기 착륙기가 생길 때까지 진행 후 type 긴급을 강제로 선언시킨 근무 (선언된 카드 반환) */
    static EmergencyCard declare(Shift s, EmergencyType type) {
        while (s.airport().waitingLandings() == 0) s.step();
        assertTrue(s.forceEmergency(type));
        s.step();
        return s.cards().stream().filter(c -> c.type() == type).findFirst().orElseThrow();
    }

    static Loadout tier(int t) {
        Loadout l = Loadout.base();
        l.tier = t;
        l.typeChance = 0;     // 무작위 유형 긴급 없이
        return l;
    }

    static Shift shift(int t, long seed) { return new Shift(GameRules.base(), tier(t), seed); }

    @Test
    void typeTable() {
        assertEquals("엔진 화재", EmergencyType.ENGINE_FIRE.nameKo());
        assertEquals(5, EmergencyType.ENGINE_FIRE.countdown());
        assertEquals(6, EmergencyType.HIJACK.countdown());
        assertEquals(5, EmergencyType.HIJACK.unlockTier());
        assertTrue(EmergencyType.BIRD_STRIKE.radio().contains("bird"));
    }

    @Test
    void fireClosesRunwayAfterLandingAndTruckShortens() {
        Shift s = shift(1, 3);
        EmergencyCard c = declare(s, EmergencyType.ENGINE_FIRE);
        assertTrue(c.countdown() <= 5);
        assertEquals(AssignResult.OK, s.assign(c.plane().id(), 2));
        s.step();
        assertTrue(s.movements().contains(new Movement(2, c.plane(), Movement.Kind.EMERGENCY_LAND)));
        assertTrue(s.incidents().closed(2));
        assertEquals(Incidents.Kind.FIRE, s.incidents().kind(2));
        assertTrue(s.dispatchTruck(2));
        for (int i = 0; i < 3; i++) s.step();
        assertFalse(s.incidents().closed(2));
    }

    @Test
    void closureStartsAfterLanding() {
        Shift s = shift(1, 4);
        EmergencyCard c = declare(s, EmergencyType.ENGINE_FIRE);
        assertFalse(s.incidents().closed(0));
        s.assign(c.plane().id(), 0);
        s.step();
        assertTrue(s.incidents().closed(0));
        // 폐쇄된 활주로: 자동 관제도, 스트립도, 카드도 쓰지 못한다
        for (int i = 0; i < 5; i++) {
            Strip st = s.board().takeoff().isEmpty() ? null : s.board().takeoff().get(0);
            if (st != null) assertEquals(AssignResult.RUNWAY_CLOSED, s.clearStrip(st.plane().id(), 0));
            s.step();
            assertTrue(s.movements().stream().noneMatch(m -> m.runwayIndex() == 0), "tick " + s.tick());
        }
    }

    @Test
    void debrisClosesUntilAllClicked() {
        Shift s = shift(3, 5);
        EmergencyCard c = declare(s, EmergencyType.BIRD_STRIKE);
        s.assign(c.plane().id(), 1);
        s.step();
        assertEquals(Incidents.Kind.DEBRIS, s.incidents().kind(1));
        int coins = s.coins();
        while (!s.incidents().debrisX(1).isEmpty()) assertTrue(s.clickDebris(1, 0));
        assertEquals(coins + 6, s.coins());
        assertFalse(s.incidents().closed(1));
    }

    @Test
    void mechanicalOnlyR1() {
        Shift s = shift(4, 6);
        EmergencyCard c = declare(s, EmergencyType.MECHANICAL);
        assertEquals(AssignResult.WRONG_RUNWAY, s.assign(c.plane().id(), 2));
        assertEquals(AssignResult.WRONG_RUNWAY, s.assign(c.plane().id(), 1));
        assertEquals(AssignResult.OK, s.assign(c.plane().id(), 0));
    }

    @Test
    void hijackHaltsNormalTraffic() {
        Shift s = shift(5, 7);
        EmergencyCard c = declare(s, EmergencyType.HIJACK);
        assertTrue(s.halted());
        for (int i = 0; i < 2; i++) {
            Strip st = s.board().takeoff().isEmpty() ? null : s.board().takeoff().get(0);
            if (st != null) assertEquals(AssignResult.HALTED, s.clearStrip(st.plane().id(), 2));
            s.step();
            assertTrue(s.movements().stream().allMatch(m -> m.kind() == Movement.Kind.EMERGENCY_LAND
                    || m.kind() == Movement.Kind.GO_AROUND), "tick " + s.tick());
            if (s.over()) return;
        }
        s.assign(c.plane().id(), 2);
        s.step();
        assertFalse(s.halted());
        boolean normal = false;
        for (int i = 0; i < 8 && !s.over(); i++) {
            ShiftBalanceTest.instantBot(s);
            s.step();
            normal |= s.movements().stream().anyMatch(m -> m.kind() == Movement.Kind.LAND || m.kind() == Movement.Kind.TAKEOFF);
        }
        assertTrue(normal);
    }

    @Test
    void typedCountdownCrashes() {
        Shift s = shift(1, 8);
        EmergencyCard c = declare(s, EmergencyType.ENGINE_FIRE);
        int start = s.tick();
        while (!s.over()) s.step();
        assertTrue(s.gameOver());
        assertTrue(s.tick() - start <= 5);
        assertEquals("엔진 화재", s.accident().orElseThrow().reason());
        assertTrue(s.accident().get().text().endsWith("엔진 화재, 미배정"));
    }

    @Test
    void medicalBonusScalesWithCountdown() {
        Shift s = shift(2, 9);
        EmergencyCard c = declare(s, EmergencyType.MEDICAL);
        int countdown = c.countdown();
        s.assign(c.plane().id(), 2);
        s.step();
        ScoreEvent e = s.scoreEvents().stream()
                .filter(x -> x.movement().kind() == Movement.Kind.EMERGENCY_LAND).findFirst().orElseThrow();
        int base = PlaneType.of(c.plane().id()).payout();
        assertEquals(Math.round((base + 20 + countdown * 5) * 1.1), e.coins());
    }

    @Test
    void lockedTypesNeverAppearAtTier1() {
        Set<EmergencyType> seen = EnumSet.noneOf(EmergencyType.class);
        for (long seed = 1; seed <= 6; seed++) {
            Loadout l = Loadout.base();
            l.typeChance = 0.05;
            Shift s = new Shift(GameRules.base(), l, seed);
            while (!s.over()) {
                ShiftBalanceTest.instantBot(s);
                s.step();
                s.cards().forEach(c -> seen.add(c.type()));
            }
        }
        assertTrue(seen.contains(EmergencyType.ENGINE_FIRE));
        assertTrue(EnumSet.of(EmergencyType.FUEL, EmergencyType.ENGINE_FIRE).containsAll(seen), seen.toString());
    }

    @Test
    void forceEmergencyNeedsWaitingLanding() {
        Shift s = shift(1, 10);
        assertFalse(s.forceEmergency(EmergencyType.ENGINE_FIRE), "대기 착륙기가 없으면 실패");
    }
}
