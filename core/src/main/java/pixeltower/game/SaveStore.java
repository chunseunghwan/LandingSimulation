package pixeltower.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** 커리어 저장 (설계 §5.5): java.util.Properties 한 파일 */
public final class SaveStore {
    private final Path file;

    public SaveStore(Path file) { this.file = file; }

    public static SaveStore standard() {
        return new SaveStore(Path.of(System.getProperty("user.home"), ".pixeltower", "save.properties"));
    }

    public boolean exists() { return Files.isRegularFile(file); }

    public void save(Career c) {
        Properties p = new Properties();
        p.setProperty("seed", Long.toString(c.seed));
        p.setProperty("tier", Integer.toString(c.tier));
        p.setProperty("shiftNo", Integer.toString(c.shiftNo));
        p.setProperty("sp", Integer.toString(c.sp));
        p.setProperty("totalSorties", Integer.toString(c.totalSorties));
        p.setProperty("bestTier", Integer.toString(c.bestTier));
        p.setProperty("streak", Integer.toString(c.streak));
        p.setProperty("longestStreak", Integer.toString(c.longestStreak));
        c.levels.forEach((id, lv) -> p.setProperty("upgrade." + id, Integer.toString(lv)));
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { p.store(w, "Pixel Tower career"); }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("저장 실패: " + file, e);
        }
    }

    /** 없거나 깨진 저장은 null */
    public Career load() {
        if (!exists()) return null;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Properties p = new Properties();
            p.load(r);
            Career c = new Career(Long.parseLong(p.getProperty("seed")));
            c.tier = num(p, "tier");
            if (c.tier < 1 || c.tier > Tiers.MAX) return null;
            c.shiftNo = num(p, "shiftNo");
            c.sp = num(p, "sp");
            c.totalSorties = num(p, "totalSorties");
            c.bestTier = Math.max(c.tier, Integer.parseInt(p.getProperty("bestTier", "1")));
            c.streak = Integer.parseInt(p.getProperty("streak", "0"));
            c.longestStreak = Integer.parseInt(p.getProperty("longestStreak", "0"));
            for (String k : p.stringPropertyNames())
                if (k.startsWith("upgrade.")) {
                    int id = Integer.parseInt(k.substring(8));
                    if (id < 1 || id > Upgrades.ALL.size()) return null;
                    c.levels.put(id, Integer.parseInt(p.getProperty(k)));
                }
            if (c.shiftNo < 1 || c.sp < 0 || c.totalSorties < 0) return null;
            return c;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public void delete() {
        try { Files.deleteIfExists(file); } catch (IOException ignored) { }
    }

    private static int num(Properties p, String k) {
        String v = p.getProperty(k);
        if (v == null) throw new IllegalArgumentException("없음: " + k);
        return Integer.parseInt(v.trim());
    }
}
