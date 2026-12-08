package pixeltower.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** 요청서 v2 §7: 저장·이어하기. 이전 버전 저장은 읽지 않는다 */
class SaveStoreTest {
    @TempDir Path dir;

    @Test
    void roundTripsEveryField() {
        Career c = Career.start(42);
        c.day = 7; c.tier = 2; c.gold = 12345; c.rep = 1500; c.sp = 4; c.bestTier = 3;
        c.runways.add(false); c.runways.add(true);
        c.cleanStreak = 4; c.dayAccidents = 1; c.pressUsed = 1;
        c.terminal = 3; c.dutyFree = 1; c.staff = 2; c.sortie = 4;
        c.skills.put(11, 2); c.skills.put(28, 1);
        c.dayProcessed = 9; c.dayGoldStart = 12000; c.dayRepStart = 1400; c.insuranceUsed = 1; c.massUsed = 1; c.totalHandled = 321;
        SaveStore s = new SaveStore(dir.resolve("a/save.properties"));
        s.save(c);
        Career l = s.load();
        assertNotNull(l);
        assertEquals(42, l.seed);
        assertEquals(7, l.day); assertEquals(2, l.tier); assertEquals(12345, l.gold); assertEquals(1500, l.rep);
        assertEquals(4, l.sp); assertEquals(3, l.bestTier);
        assertEquals(c.runways, l.runways);
        assertEquals(3, l.terminal); assertEquals(1, l.dutyFree); assertEquals(2, l.staff); assertEquals(4, l.sortie);
        assertEquals(c.skills, l.skills);
        assertEquals(9, l.dayProcessed); assertEquals(12000, l.dayGoldStart); assertEquals(1400, l.dayRepStart);
        assertEquals(1, l.insuranceUsed); assertEquals(1, l.massUsed); assertEquals(321, l.totalHandled);
        assertEquals(4, l.cleanStreak); assertEquals(1, l.dayAccidents); assertEquals(1, l.pressUsed);
    }

    @Test
    void missingCorruptOrOldSavesLoadAsNull() throws Exception {
        Path f = dir.resolve("save.properties");
        SaveStore s = new SaveStore(f);
        assertNull(s.load());
        assertFalse(s.exists());
        Files.writeString(f, "seed=1\ntier=2\nshiftNo=3\nsp=0\ntotalSorties=0\n");      // v1 저장
        assertNull(s.load());
        Files.writeString(f, "garbage");
        assertNull(s.load());
        s.save(Career.start(1));
        Files.writeString(f, Files.readString(f).replace("tier=0", "tier=9"));
        assertNull(s.load(), "범위를 벗어난 등급");
    }

    @Test
    void deleteRemovesFile() {
        SaveStore s = new SaveStore(dir.resolve("x.properties"));
        s.save(Career.start(1));
        assertTrue(s.exists());
        s.delete();
        assertFalse(s.exists());
    }
}
