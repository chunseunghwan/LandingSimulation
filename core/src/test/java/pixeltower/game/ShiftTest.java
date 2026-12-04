package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.Movement;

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
        assertTrue(text.matches("\\d\\d:\\d\\d [A-Z0-9]{2}\\d{3} 연료 부족, 미배정"), text);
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
    void coinsFollowPayout() {
        Shift s = new Shift(GameRules.base(), 11);
        int seenEmergency = 0;
        while (!s.over()) {
            ShiftBalanceTest.instantBot(s);
            int before = s.coins();
            s.step();
            int sum = 0;
            for (Movement m : s.movements()) {
                sum += s.payout(m);
                if (m.kind() == Movement.Kind.EMERGENCY_LAND) {
                    seenEmergency++;
                    assertEquals(PlaneType.of(m.plane().id()).payout() + GameRules.base().emergencyBonus(), s.payout(m));
                }
                if (m.kind() == Movement.Kind.GO_AROUND) assertEquals(0, s.payout(m));
            }
            assertEquals(sum, s.coins() - before, "tick " + s.tick());
        }
        assertTrue(seenEmergency > 0);
        assertEquals(seenEmergency, s.emergenciesHandled());
    }
}
