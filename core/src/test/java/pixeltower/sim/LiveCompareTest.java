package pixeltower.sim;

import org.junit.jupiter.api.Test;
import pixeltower.model.Statistics;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LiveCompareTest {

    static LiveCompare runToEnd(long seed, int steps) {
        LiveCompare lc = new LiveCompare(seed, steps);
        int guard = 0;
        while (!lc.finished() && guard++ < 1_000_000) lc.step();
        return lc;
    }

    @Test
    void bothAirportsDrainAndMatchReport() {
        LiveCompare lc = runToEnd(5, 50);
        assertTrue(lc.finished());
        assertTrue(lc.left().isIdle());
        assertTrue(lc.right().isIdle());
        assertTrue(lc.now() >= 50);

        Map<String, Statistics> live = lc.results();
        Map<String, Statistics> report = SimulationReport.compareStats(new SimulationReport.Options(5, 50, 10, 3));
        assertEquals(List.copyOf(report.keySet()), List.copyOf(live.keySet()));
        for (String k : report.keySet()) {
            Statistics a = live.get(k), b = report.get(k);
            assertEquals(b.avgLandingWait(), a.avgLandingWait(), k);
            assertEquals(b.avgTakeoffWait(), a.avgTakeoffWait(), k);
            assertEquals(b.avgRemainLimit(), a.avgRemainLimit(), k);
            assertEquals(b.getEmergencies(), a.getEmergencies(), k);
            assertEquals(b.getCrashes(), a.getCrashes(), k);
            assertEquals(b.getMaxLandingQueue(), a.getMaxLandingQueue(), k);
        }
    }

    @Test
    void sameArrivalsWithSameIds() {
        LiveCompare lc = new LiveCompare(3, 20);
        lc.step();
        List<String> a = lc.log(false).stream().filter(s -> s.contains("도착")).toList();
        List<String> b = lc.log(true).stream().filter(s -> s.contains("도착")).toList();
        assertEquals(a, b);
        lc.step();   // 두 번째 시간에도 (교대로 진행해도) id가 섞이지 않음
        assertEquals(lc.log(false).stream().filter(s -> s.contains("도착")).toList(),
                lc.log(true).stream().filter(s -> s.contains("도착")).toList());
    }

    @Test
    void stepAfterFinishedDoesNothing() {
        LiveCompare lc = runToEnd(5, 30);
        int now = lc.now();
        lc.step();
        lc.step();
        assertEquals(now, lc.now());
        assertTrue(lc.log(false).isEmpty() && lc.log(true).isEmpty());
    }

    @Test
    void historyRecordsEveryStepForBoth() {
        LiveCompare lc = runToEnd(9, 40);
        assertEquals(lc.now(), lc.leftHistory().size());
        assertEquals(lc.now(), lc.rightHistory().size());
    }

    @Test
    void resultsBeforeFinishThrows() {
        assertThrows(IllegalStateException.class, () -> new LiveCompare(1, 10).results());
    }
}
