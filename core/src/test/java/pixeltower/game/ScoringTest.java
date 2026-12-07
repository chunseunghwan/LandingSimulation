package pixeltower.game;

import org.junit.jupiter.api.Test;
import pixeltower.model.AirPlane;
import pixeltower.model.Movement;

import static org.junit.jupiter.api.Assertions.*;

class ScoringTest {

    /** 기종이 type인 착륙기 (id에서 기종이 정해지므로 맞는 id가 나올 때까지 만든다) */
    static AirPlane plane(PlaneType type) {
        while (true) {
            AirPlane p = AirPlane.landing(0, 30);
            if (PlaneType.of(p.id()) == type) return p;
        }
    }

    static Movement land(PlaneType t) { return new Movement(0, plane(t), Movement.Kind.LAND); }

    @Test
    void manualDoublesAndCombos() {
        Scoring s = new Scoring(Loadout.base(), 20);
        ScoreEvent a = s.manual(land(PlaneType.SMALL), 5);
        assertEquals(22, a.coins());            // 10 × 2 × 1.1
        assertTrue(a.manual());
        assertEquals(1, a.combo());
        ScoreEvent b = s.manual(land(PlaneType.SMALL), 5);
        assertEquals(24, b.coins());            // 10 × 2 × 1.2
        assertEquals(2, s.combo());
        assertEquals(2, s.bestCombo());
    }

    @Test
    void comboCapped() {
        Scoring s = new Scoring(Loadout.base(), 20);
        for (int i = 0; i < 15; i++) s.manual(land(PlaneType.SMALL), 5);
        assertEquals(2.0, s.multiplier(), 1e-9);
        assertEquals(40, s.manual(land(PlaneType.SMALL), 5).coins());
    }

    @Test
    void comboExpiresAfterWindow() {
        Scoring s = new Scoring(Loadout.base(), 20);
        s.manual(land(PlaneType.SMALL), 5);
        assertEquals(1f, s.comboTimer(), 1e-6);
        for (int i = 0; i < 5; i++) s.tick();
        assertEquals(1, s.combo());
        s.tick();
        assertEquals(0, s.combo());
        s.manual(land(PlaneType.SMALL), 5);
        s.breakCombo();
        assertEquals(0, s.combo());
        assertEquals(1, s.bestCombo());
    }

    @Test
    void perfectWhenWaitedTwoOrLess() {
        Scoring s = new Scoring(Loadout.base(), 20);
        ScoreEvent e = s.manual(land(PlaneType.MEDIUM), 2);
        assertTrue(e.perfect());
        assertEquals(33 + 11, e.coins());        // 15×2×1.1 + 10×1.1
        assertFalse(s.manual(land(PlaneType.MEDIUM), 3).perfect());
    }

    @Test
    void autoPaysBaseNoCombo() {
        Scoring s = new Scoring(Loadout.base(), 20);
        ScoreEvent e = s.auto(land(PlaneType.LARGE));
        assertEquals(25, e.coins());
        assertFalse(e.manual());
        assertEquals(0, s.combo());
    }

    @Test
    void emergencyUsesBonusAndCombo() {
        Scoring s = new Scoring(Loadout.base(), 20);
        ScoreEvent e = s.emergency(new Movement(0, plane(PlaneType.SMALL), Movement.Kind.EMERGENCY_LAND), 0);
        assertEquals(33, e.coins());             // (10 + 20) × 1.1
        assertEquals(1, s.combo());
    }
}
