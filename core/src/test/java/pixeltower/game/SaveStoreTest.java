package pixeltower.game;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SaveStoreTest {
    @TempDir Path dir;

    @Test
    void saveRoundTrip() {
        Career c = new Career(77);
        c.tier = 3; c.shiftNo = 9; c.sp = 1234; c.totalSorties = 2600; c.bestTier = 3; c.streak = 2; c.longestStreak = 5;
        c.levels.put(1, 2); c.levels.put(28, 1);
        SaveStore store = new SaveStore(dir.resolve("sub/save.properties"));
        assertFalse(store.exists());
        store.save(c);
        assertTrue(store.exists());
        Career d = store.load();
        assertEquals(c.tier, d.tier); assertEquals(c.shiftNo, d.shiftNo); assertEquals(c.sp, d.sp);
        assertEquals(c.totalSorties, d.totalSorties); assertEquals(c.bestTier, d.bestTier);
        assertEquals(c.streak, d.streak); assertEquals(c.longestStreak, d.longestStreak);
        assertEquals(c.levels, d.levels);
        assertEquals(c.seedForShift(), d.seedForShift());
    }

    @Test
    void corruptSaveLoadsAsNull() throws Exception {
        Path f = dir.resolve("save.properties");
        Files.writeString(f, "tier=abc\nshiftNo=2\n");
        assertNull(new SaveStore(f).load());
        Files.writeString(f, "tier=9\nshiftNo=2\nsp=0\ntotalSorties=0\nseed=1\n");
        assertNull(new SaveStore(f).load());
    }

    @Test
    void missingSaveLoadsAsNull() {
        assertNull(new SaveStore(dir.resolve("none.properties")).load());
    }

    @Test
    void deleteRemovesSave() {
        SaveStore s = new SaveStore(dir.resolve("save.properties"));
        s.save(new Career(1));
        s.delete();
        assertFalse(s.exists());
    }
}
