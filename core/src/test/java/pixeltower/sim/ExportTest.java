package pixeltower.sim;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pixeltower.model.Statistics;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExportTest {

    @Test
    void writeTextCreatesMissingDirs(@TempDir Path tmp) throws Exception {
        Path dir = tmp.resolve("a").resolve("b");
        Path f = Export.writeText(dir, "report", "안녕 시뮬레이션\n두 번째 줄");
        assertTrue(Files.exists(f));
        assertEquals("안녕 시뮬레이션\n두 번째 줄", Files.readString(f, StandardCharsets.UTF_8));
        String name = f.getFileName().toString();
        assertTrue(name.startsWith("report_") && name.endsWith(".txt"), name);
        assertEquals(dir, f.getParent());
    }

    @Test
    void compareStatsKeepsOrder() {
        Map<String, Statistics> m = SimulationReport.compareStats(new SimulationReport.Options(3, 100, 10, 3));
        assertEquals(List.of("Baseline", "LRU"), List.copyOf(m.keySet()));
    }

    @Test
    void csvHasHeaderAndNineRows() {
        String csv = Export.toCsv(SimulationReport.compareStats(new SimulationReport.Options(3, 100, 10, 3)));
        List<String> lines = csv.lines().toList();
        assertEquals("지표,Baseline,LRU", lines.get(0));
        assertEquals(10, lines.size());
        for (String l : lines) assertEquals(2, l.chars().filter(c -> c == ',').count(), l);
        assertTrue(lines.get(1).matches("[^,]+,-?\\d+\\.\\d{2},-?\\d+\\.\\d{2}"), lines.get(1));
    }

    @Test
    void writeCsvRoundTripsUtf8(@TempDir Path tmp) throws Exception {
        Path f = Export.writeCsv(tmp, "compare",
                SimulationReport.compareStats(new SimulationReport.Options(3, 100, 10, 3)));
        assertTrue(f.getFileName().toString().endsWith(".csv"));
        assertTrue(Files.readString(f, StandardCharsets.UTF_8).contains("평균 이륙 대기 시간"));
    }

    @Test
    void writeFailsWhenTargetIsAFile(@TempDir Path tmp) throws Exception {
        Path blocker = tmp.resolve("blocker");
        Files.writeString(blocker, "x");
        assertThrows(java.io.IOException.class, () -> Export.writeText(blocker.resolve("sub"), "report", "t"));
    }

    @Test
    void exportsDirUnderUserHome() {
        assertTrue(Export.exportsDir().endsWith(Path.of(".pixeltower", "exports")));
    }
}
