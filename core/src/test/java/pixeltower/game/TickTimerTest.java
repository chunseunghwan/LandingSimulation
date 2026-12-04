package pixeltower.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TickTimerTest {

    @Test
    void normalFramesAccumulate() {
        TickTimer t = new TickTimer(0.75f);
        int sum = t.advance(0.25f);
        float a1 = t.alpha();
        sum += t.advance(0.25f);
        float a2 = t.alpha();
        assertTrue(a1 > 0 && a2 > a1, a1 + " " + a2);
        sum += t.advance(0.25f);
        assertEquals(1, sum);
        assertTrue(t.alpha() < a2);
    }

    @Test
    void longFrameRunsAtMostOneTick() {
        TickTimer t = new TickTimer(0.75f);
        assertEquals(1, t.advance(3.0f));
        assertEquals(0, t.advance(0f));
        assertTrue(t.alpha() >= 0 && t.alpha() < 1);
    }

    @Test
    void pausedRunsNothing() {
        TickTimer t = new TickTimer(0.75f);
        assertEquals(0, t.advance(0.5f));
        t.setPaused(true);
        assertTrue(t.paused());
        assertEquals(0, t.advance(1.0f));
        t.setPaused(false);
        assertEquals(1, t.advance(0.25f));   // 0.5 누적이 남아 있었다
    }
}
