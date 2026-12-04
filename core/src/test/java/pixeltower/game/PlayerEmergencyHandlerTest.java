package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.*;
import pixeltower.policy.BaselinePolicy;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class PlayerEmergencyHandlerTest {

    static AirPort.Arrivals scripted(Map<Integer, int[]> fuels) {
        return new AirPort.Arrivals() {
            public int[] landingFuels(int t) { return fuels.getOrDefault(t, new int[0]); }
            public int takeoffCount(int t)   { return 0; }
        };
    }

    PlayerEmergencyHandler handler = new PlayerEmergencyHandler(8);

    AirPort airport(Map<Integer, int[]> fuels) {
        return new AirPort(scripted(fuels), new BaselinePolicy(), AirportConfig.assignment(), handler);
    }

    AirPort.Arrivals withTakeoffs(Map<Integer, int[]> fuels, Map<Integer, Integer> takeoffs) {
        return new AirPort.Arrivals() {
            public int[] landingFuels(int t) { return fuels.getOrDefault(t, new int[0]); }
            public int takeoffCount(int t)   { return takeoffs.getOrDefault(t, 0); }
        };
    }

    @Test
    void fuelBelowThresholdBecomesCard() {
        AirPort ap = airport(Map.of(1, new int[]{8}));
        ap.step();
        assertEquals(1, handler.cards().size());
        EmergencyCard c = handler.cards().get(0);
        assertEquals(8, c.countdown());
        assertEquals(-1, c.reservedRunway());
        assertEquals("연료 부족", c.reason());
        assertEquals(0, ap.waitingLandings());
    }

    @Test
    void countdownDecreasesAndCrashesAtZero() {
        AirPort ap = airport(Map.of(1, new int[]{8}));
        ap.step();
        AirPlane p = handler.cards().get(0).plane();
        for (int expected = 7; expected >= 1; expected--) {
            ap.step();
            assertEquals(expected, handler.cards().get(0).countdown());
            assertEquals(0, ap.getStats().getCrashes());
        }
        ap.step();
        assertEquals(1, ap.getStats().getCrashes());
        assertEquals(List.of(p), handler.crashedLastStep());
        assertTrue(handler.cards().isEmpty());
        ap.step();
        assertTrue(handler.crashedLastStep().isEmpty());
    }

    @Test
    void assignedCardLandsNextStepAndBlocksRunway() {
        AirPort ap = new AirPort(withTakeoffs(Map.of(1, new int[]{8}), Map.of(1, 3, 2, 3)),
                new BaselinePolicy(), AirportConfig.assignment(), handler);
        ap.step();
        int id = handler.cards().get(0).plane().id();
        assertEquals(AssignResult.OK, handler.assign(id, 2, 3));
        assertEquals(2, handler.cards().get(0).reservedRunway());
        ap.step();
        assertTrue(ap.movements().contains(new Movement(2, findPlane(ap, id), Movement.Kind.EMERGENCY_LAND)));
        assertTrue(ap.movements().stream().noneMatch(m -> m.runwayIndex() == 2 && m.kind() == Movement.Kind.TAKEOFF));
        assertTrue(handler.cards().isEmpty());
        assertEquals(0, ap.getStats().getCrashes());
    }

    static AirPlane findPlane(AirPort ap, int id) {
        return ap.movements().stream().map(Movement::plane).filter(p -> p.id() == id).findFirst().orElseThrow();
    }

    @Test
    void cardAssignedAtCountdownOneLands() {
        AirPort ap = airport(Map.of(1, new int[]{8}));
        ap.step();
        while (handler.cards().get(0).countdown() > 1) ap.step();
        int id = handler.cards().get(0).plane().id();
        assertEquals(AssignResult.OK, handler.assign(id, 2, 3));
        ap.step();
        assertEquals(Movement.Kind.EMERGENCY_LAND, ap.movements().get(0).kind());
        assertEquals(0, ap.getStats().getCrashes());
        assertTrue(handler.cards().isEmpty());
    }

    @Test
    void assignToRunwayWithApproachingPlaneCausesGoAround() {
        // 연료 40 8대(큐마다 2대) + 연료 5 하나(즉시 카드)
        AirPort ap = airport(Map.of(1, new int[]{40, 40, 40, 40, 40, 40, 40, 40, 5}));
        ap.step();
        int id = handler.cards().get(0).plane().id();
        assertEquals(AssignResult.OK, handler.assign(id, 0, 3));
        ap.step();
        List<Movement> ms = ap.movements();
        assertEquals(Movement.Kind.GO_AROUND, ms.get(0).kind());
        assertEquals(0, ms.get(0).runwayIndex());
        assertEquals(new Movement(0, ms.get(1).plane(), Movement.Kind.EMERGENCY_LAND), ms.get(1));
        assertEquals(id, ms.get(1).plane().id());
    }

    @Test
    void secondCardSameRunwaySameTickRejected() {
        AirPort ap = airport(Map.of(1, new int[]{5, 6}));
        ap.step();
        assertEquals(2, handler.cards().size());
        int a = handler.cards().get(0).plane().id(), b = handler.cards().get(1).plane().id();
        assertEquals(AssignResult.OK, handler.assign(a, 1, 3));
        assertEquals(AssignResult.RUNWAY_RESERVED, handler.assign(b, 1, 3));
        assertEquals(-1, handler.cards().get(1).reservedRunway());
        assertEquals(AssignResult.ALREADY_ASSIGNED, handler.assign(a, 2, 3));
        assertEquals(1, handler.cards().get(0).reservedRunway());
        assertEquals(AssignResult.NO_SUCH_CARD, handler.assign(9999, 2, 3));
        assertEquals(AssignResult.NO_SUCH_RUNWAY, handler.assign(b, 3, 3));
        assertEquals(AssignResult.NO_SUCH_RUNWAY, handler.assign(b, -1, 3));
        assertThrows(UnsupportedOperationException.class, () -> handler.cards().clear());
    }
}
