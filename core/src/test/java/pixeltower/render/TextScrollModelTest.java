package pixeltower.render;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextScrollModelTest {
    static List<String> lines(int n) {
        List<String> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) l.add("line " + i);
        return l;
    }

    @Test
    void longTextOnlyVisibleRange() {
        TextScrollModel m = new TextScrollModel(lines(40_000), 20);
        m.toBottom();
        assertEquals(39_980, m.first());
        assertEquals(40_000, m.lastExclusive());
        m.scrollBy(-1_000_000);
        assertEquals(0, m.first());
        assertEquals(20, m.lastExclusive());
    }

    @Test
    void shortTextNeverScrolls() {
        TextScrollModel m = new TextScrollModel(lines(10), 20);
        m.toBottom();
        assertEquals(0, m.first());
        assertEquals(10, m.lastExclusive());
        m.scrollBy(5);
        assertEquals(0, m.first());
    }

    @Test
    void pageMovesByVisibleLines() {
        TextScrollModel m = new TextScrollModel(lines(100), 20);
        m.page(1);
        assertEquals(20, m.first());
        m.page(-1);
        m.page(-1);
        assertEquals(0, m.first());
        m.toBottom();
        m.toTop();
        assertEquals(0, m.first());
    }

    @Test
    void replacingLinesClampsPosition() {
        TextScrollModel m = new TextScrollModel(lines(100), 20);
        m.toBottom();
        m.setLines(lines(30));
        assertEquals(10, m.first());
        assertEquals(30, m.lastExclusive());
    }
}
