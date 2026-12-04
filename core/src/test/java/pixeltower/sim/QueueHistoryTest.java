package pixeltower.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueueHistoryTest {
    @Test
    void recordsAndMax() {
        QueueHistory h = new QueueHistory();
        assertEquals(0, h.max());
        h.record(1, 2, 3);
        h.record(2, 7, 1);
        h.record(3, 0, 4);
        assertEquals(3, h.size());
        assertEquals(8, h.max());
        assertEquals(7, h.landingAt(1));
        assertEquals(4, h.takeoffAt(2));
        assertEquals(8, h.totalAt(1));
    }
}
