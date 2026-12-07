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

    @Test
    void scaleSlowsTicks() {
        TickTimer t = new TickTimer(0.75f);
        t.setScale(3);
        int ticks = 0;
        for (int i = 0; i < 72; i++) ticks += t.advance(0.0625f);  // 4.5초 (2진수로 정확한 값)
        assertEquals(2, ticks);                                    // 2.25초에 한 틱
        assertEquals(3f, t.scale());
        t.setScale(1);
        for (int i = 0; i < 12; i++) ticks += t.advance(0.0625f);  // 0.75초
        assertEquals(3, ticks);
    }
}
