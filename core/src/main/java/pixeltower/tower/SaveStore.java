package pixeltower.tower;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** 진행 저장 (요청서 v2 §7): java.util.Properties 한 파일, version=2. 이전 버전·깨진 파일은 null */
public final class SaveStore {
    static final String VERSION = "2";
    private final Path file;

    public SaveStore(Path file) { this.file = file; }

    public static SaveStore standard() {
        return new SaveStore(Path.of(System.getProperty("user.home"), ".pixeltower", "save.properties"));
    }

    public boolean exists() { return Files.isRegularFile(file); }

    public void save(Career c) {
        Properties p = new Properties();
        p.setProperty("version", VERSION);
        p.setProperty("seed", Long.toString(c.seed));
        put(p, "day", c.day); put(p, "tier", c.tier); put(p, "gold", c.gold); put(p, "rep", c.rep);
        put(p, "sp", c.sp); put(p, "bestTier", c.bestTier);
        StringBuilder rw = new StringBuilder();
        for (boolean f : c.runways) rw.append(f ? 'F' : 'M');
        p.setProperty("runways", rw.toString());
        put(p, "terminal", c.terminal); put(p, "dutyFree", c.dutyFree); put(p, "staff", c.staff); put(p, "sortie", c.sortie);
        put(p, "dayProcessed", c.dayProcessed); put(p, "dayGoldStart", c.dayGoldStart); put(p, "dayRepStart", c.dayRepStart);
        put(p, "insuranceUsed", c.insuranceUsed); put(p, "massUsed", c.massUsed);
        put(p, "cleanStreak", c.cleanStreak); put(p, "dayAccidents", c.dayAccidents); put(p, "pressUsed", c.pressUsed);
        p.setProperty("totalHandled", Long.toString(c.totalHandled));
        c.skills.forEach((id, lv) -> put(p, "skill." + id, lv));
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { p.store(w, "Pixel Tower v2"); }
        } catch (IOException e) {
            throw new UncheckedIOException("저장 실패: " + file, e);
        }
    }

    public Career load() {
        if (!exists()) return null;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Properties p = new Properties();
            p.load(r);
            if (!VERSION.equals(p.getProperty("version"))) return null;
            Career c = new Career();
            c.seed = Long.parseLong(p.getProperty("seed"));
            c.day = num(p, "day"); c.tier = num(p, "tier"); c.gold = num(p, "gold"); c.rep = num(p, "rep");
            c.sp = num(p, "sp"); c.bestTier = Math.max(c.tier, num(p, "bestTier"));
            for (char ch : p.getProperty("runways", "").toCharArray()) {
                if (ch != 'F' && ch != 'T' && ch != 'M') return null;      // T = 예전 이륙 전용 → 고속
                c.runways.add(ch != 'M');
            }
            c.terminal = num(p, "terminal"); c.dutyFree = num(p, "dutyFree"); c.staff = num(p, "staff"); c.sortie = num(p, "sortie");
            c.dayProcessed = num(p, "dayProcessed"); c.dayGoldStart = num(p, "dayGoldStart"); c.dayRepStart = num(p, "dayRepStart");
            c.insuranceUsed = num(p, "insuranceUsed"); c.massUsed = num(p, "massUsed");
            c.cleanStreak = opt(p, "cleanStreak"); c.dayAccidents = opt(p, "dayAccidents"); c.pressUsed = opt(p, "pressUsed");
            c.totalHandled = Long.parseLong(p.getProperty("totalHandled", "0").trim());
            for (String k : p.stringPropertyNames())
                if (k.startsWith("skill.")) {
                    int id = Integer.parseInt(k.substring(6));
                    if (id < 1 || id > Skills.ALL.size()) return null;
                    c.skills.put(id, num(p, k));
                }
            if (c.day < 1 || c.tier < 0 || c.tier > 4 || c.runways.isEmpty() || c.gold < 0 || c.rep < 0 || c.sp < 0) return null;
            return c;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public void delete() {
        try { Files.deleteIfExists(file); } catch (IOException ignored) { }
    }

    private static void put(Properties p, String k, int v) { p.setProperty(k, Integer.toString(v)); }

    /** 나중에 생긴 항목: 없으면 0 */
    private static int opt(Properties p, String k) { return p.getProperty(k) == null ? 0 : num(p, k); }

    private static int num(Properties p, String k) {
        String v = p.getProperty(k);
        if (v == null) throw new IllegalArgumentException("없음: " + k);
        return Integer.parseInt(v.trim());
    }
}
