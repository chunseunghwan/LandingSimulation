package pixeltower.model;

import org.junit.jupiter.api.Test;
import pixeltower.policy.BaselinePolicy;
import pixeltower.policy.SchedulingPolicy;

import java.util.*;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

class AirPortGameHooksTest {

    /** 시간별로 정해 둔 착륙기 연료·이륙기 수를 돌려주는 도착 */
    static AirPort.Arrivals scripted(Map<Integer, int[]> fuels, Map<Integer, Integer> takeoffs) {
        return new AirPort.Arrivals() {
            public int[] landingFuels(int t) { return fuels.getOrDefault(t, new int[0]); }
            public int takeoffCount(int t)   { return takeoffs.getOrDefault(t, 0); }
        };
    }

    /** 받은 목록·호출 수를 기록하고, 필요하면 action으로 ctx를 쓴다 */
    static final class Recorder implements EmergencyHandler {
        final int threshold;
        final boolean every;
        final List<List<AirPlane>> calls = new ArrayList<>();
        BiConsumer<List<Runway>, EmergencyContext> action = (r, c) -> {};
        Recorder(int threshold, boolean every) { this.threshold = threshold; this.every = every; }
        @Override public int declareAt()      { return threshold; }
        @Override public boolean everyStep()  { return every; }
        @Override public void handle(List<AirPlane> e, List<Runway> runways, SchedulingPolicy p, EmergencyContext ctx) {
            calls.add(List.copyOf(e));
            action.accept(runways, ctx);
        }
    }

    static AirPort airport(AirPort.Arrivals a, EmergencyHandler h) {
        return new AirPort(a, new BaselinePolicy(), AirportConfig.assignment(), h);
    }

    static int[] fill(int n, int fuel, int... tail) {
        int[] f = new int[n + tail.length];
        Arrays.fill(f, 0, n, fuel);
        System.arraycopy(tail, 0, f, n, tail.length);
        return f;
    }

    @Test
    void declaresAtThreshold() {
        Recorder h = new Recorder(8, false);
        // 연료 40 16대 뒤에 연료 12 하나 → 큐 뒤쪽이라 제한시간 8이 될 때까지 일반 착륙하지 않는다
        AirPort ap = airport(scripted(Map.of(1, fill(16, 40, 12)), Map.of()), h);
        ap.step();
        assertTrue(h.calls.isEmpty() || h.calls.get(0).isEmpty());
        int target = 34;   // 17번째 착륙기 id = 2*17
        for (int step = 2; step <= 5; step++) {
            ap.step();
            if (step < 5) assertTrue(h.calls.stream().allMatch(List::isEmpty), "step " + step);
        }
        assertEquals(1, h.calls.size());
        assertEquals(1, h.calls.get(0).size());
        AirPlane p = h.calls.get(0).get(0);
        assertEquals(target, p.id());
        assertEquals(8, p.limitTime());
        for (Runway r : ap.runways())
            for (ArrayDeque<AirPlane> q : r.landingQueues()) assertFalse(q.contains(p));
    }

    @Test
    void declaresFreshArrivalAtOrBelowThreshold() {
        Recorder h = new Recorder(8, false);
        AirPort ap = airport(scripted(Map.of(1, new int[]{5}), Map.of()), h);
        ap.step();
        assertEquals(1, h.calls.size());
        assertEquals(5, h.calls.get(0).get(0).limitTime());
        assertEquals(0, ap.waitingLandings());
    }

    @Test
    void everyStepHandlerCalledEvenWithoutEmergencies() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(), Map.of()), h);
        for (int i = 0; i < 3; i++) ap.step();
        assertEquals(3, h.calls.size());
        assertTrue(h.calls.stream().allMatch(List::isEmpty));
    }

    @Test
    void goAroundMovesApproachingPlaneToBackMinusTwo() {
        Recorder h = new Recorder(0, true);
        // t=1: 8대 → 큐 4개에 2대씩. step 1에 R1·R2가 하나씩 착륙. step 2에 핸들러가 R1 복행
        AirPort ap = airport(scripted(Map.of(1, fill(8, 30)), Map.of()), h);
        ap.step();
        Runway r1 = ap.runways().get(0);
        AirPlane[] got = new AirPlane[1];
        AirPlane expected = firstNonEmpty(r1).peek();
        int before = expected.limitTime();   // step 2 시작 시 1 더 줄어든다
        h.action = (rw, ctx) -> { if (got[0] == null) got[0] = ctx.goAround(rw.get(0)); };
        ap.step();
        assertSame(expected, got[0]);
        assertEquals(before - 1 - 2, got[0].limitTime());
        boolean atBack = false;
        for (Runway r : ap.runways())
            for (ArrayDeque<AirPlane> q : r.landingQueues()) if (q.peekLast() == got[0]) atBack = true;
        assertTrue(atBack);
        assertTrue(ap.movements().contains(new Movement(0, got[0], Movement.Kind.GO_AROUND)));
        assertTrue(ap.getLog().contains("R1: 복행 #" + got[0].id()));
    }

    static ArrayDeque<AirPlane> firstNonEmpty(Runway r) {
        for (ArrayDeque<AirPlane> q : r.landingQueues()) if (!q.isEmpty()) return q;
        return null;
    }

    @Test
    void goAroundWithoutLandingQueueReturnsNull() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(1, fill(4, 30)), Map.of()), h);
        AirPlane[] got = {AirPlane.landing(0, 10)};
        h.action = (rw, ctx) -> got[0] = ctx.goAround(rw.get(2));
        ap.step();
        assertNull(got[0]);
        assertTrue(ap.movements().stream().noneMatch(m -> m.kind() == Movement.Kind.GO_AROUND));
    }

    @Test
    void movementsRecordedAndClearedEachStep() {
        // t=1: 연료 30 하나(일반 착륙), 연료 5 하나(긴급 → R3), 이륙기 3대
        EmergencyHandler h = new EmergencyHandler() {
            @Override public int declareAt() { return 8; }
            @Override public void handle(List<AirPlane> e, List<Runway> rw, SchedulingPolicy p, EmergencyContext ctx) {
                for (AirPlane a : e) ctx.land(a, rw.get(2));
            }
        };
        AirPort ap = airport(scripted(Map.of(1, new int[]{30, 5}), Map.of(1, 3)), h);
        ap.step();
        Set<Movement.Kind> kinds = EnumSet.noneOf(Movement.Kind.class);
        for (Movement m : ap.movements()) {
            kinds.add(m.kind());
            String prefix = "R" + (m.runwayIndex() + 1) + ": ";
            assertTrue(ap.getLog().stream().anyMatch(l -> l.startsWith(prefix) && l.endsWith("#" + m.plane().id())),
                    m + " / " + ap.getLog());
        }
        assertEquals(EnumSet.of(Movement.Kind.LAND, Movement.Kind.TAKEOFF, Movement.Kind.EMERGENCY_LAND), kinds);
        assertEquals(Movement.Kind.EMERGENCY_LAND, ap.movements().get(0).kind());   // 긴급 처리 → 일반 처리 순
        ap.step();   // 남은 이륙기 하나가 있을 수 있으니 한 번 더
        ap.step();
        assertTrue(ap.movements().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> ap.movements().clear());
    }

    // ───────── 직접 처리 훅 (게임) ─────────

    @Test
    void clearLandsHeadOnLandableRunway() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(1, fill(8, 40)), Map.of()), h);
        ap.step();                                       // R1·R2가 하나씩 착륙, 6대 남음
        Runway r1 = ap.runways().get(0);
        ArrayDeque<AirPlane> q = firstNonEmpty(r1);
        AirPlane head = q.peek();
        boolean[] ok = new boolean[1];
        h.action = (rw, ctx) -> ok[0] = ctx.clear(rw.get(1), q);   // R1 큐 선두를 R2에
        int landsBefore = ap.getStats().getLands();
        ap.step();
        assertTrue(ok[0]);
        assertTrue(ap.movements().contains(new Movement(1, head, Movement.Kind.LAND)));
        assertEquals(1, ap.movements().stream().filter(m -> m.runwayIndex() == 1).count(), "R2는 한 번만");
        assertEquals(landsBefore + 2, ap.getStats().getLands());   // 직접 처리 + R1 일반 착륙
        assertTrue(ap.getLog().contains("R2: 착륙 #" + head.id()));
    }

    @Test
    void clearTakeoffOnTakeoffOnlyRunway() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(), Map.of(1, 6)), h);
        ap.step();                                       // 3대 이륙, 3대 남음 (큐마다 1대)
        ArrayDeque<AirPlane> q = ap.runways().get(0).takeoffQueue();
        AirPlane head = q.peek();
        assertNotNull(head);
        boolean[] ok = new boolean[1];
        h.action = (rw, ctx) -> ok[0] = ctx.clear(rw.get(2), q);
        ap.step();
        assertTrue(ok[0]);
        assertTrue(ap.movements().contains(new Movement(2, head, Movement.Kind.TAKEOFF)));
    }

    @Test
    void clearLandingOnTakeoffOnlyRunwayRefused() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(1, fill(8, 40)), Map.of()), h);
        ap.step();
        ArrayDeque<AirPlane> q = firstNonEmpty(ap.runways().get(0));
        AirPlane head = q.peek();
        boolean[] ok = {true};
        int[] sizeAfter = new int[1];
        h.action = (rw, ctx) -> { ok[0] = ctx.clear(rw.get(2), q); sizeAfter[0] = q.size(); };
        int before = q.size();
        ap.step();
        assertFalse(ok[0]);
        assertEquals(before, sizeAfter[0]);
        assertTrue(ap.movements().stream().noneMatch(m -> m.runwayIndex() == 2 && m.plane() == head));
    }

    @Test
    void clearOnUsedRunwayRefused() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(1, fill(8, 40)), Map.of()), h);
        ap.step();
        Runway r1 = ap.runways().get(0);
        boolean[] ok = {false, true};
        h.action = (rw, ctx) -> {
            ok[0] = ctx.clear(rw.get(0), firstNonEmpty(rw.get(0)));
            ArrayDeque<AirPlane> next = firstNonEmpty(rw.get(1));
            ok[1] = ctx.clear(rw.get(0), next);
        };
        ap.step();
        assertTrue(ok[0]);
        assertFalse(ok[1]);
    }

    @Test
    void goAroundWithZeroFuelLoss() {
        Recorder h = new Recorder(0, true);
        AirPort ap = airport(scripted(Map.of(1, fill(8, 30)), Map.of()), h);
        ap.step();
        AirPlane expected = firstNonEmpty(ap.runways().get(0)).peek();
        int before = expected.limitTime();
        AirPlane[] got = new AirPlane[1];
        h.action = (rw, ctx) -> { if (got[0] == null) got[0] = ctx.goAround(rw.get(0), 0); };
        ap.step();
        assertSame(expected, got[0]);
        assertEquals(before - 1, got[0].limitTime());    // step 시작 때의 1만 줄었다
    }

    @Test
    void initialLimitKept() {
        AirPlane p = AirPlane.landing(0, 20);
        p.tick();
        p.tick();
        assertEquals(18, p.limitTime());
        assertEquals(20, p.initialLimit());
    }
}
