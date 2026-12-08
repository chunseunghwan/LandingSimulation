package pixeltower.tower;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 요청서 v2 §6: 능력치 30종 (슬로모션 삭제, 일괄 관제 추가, §6.3 조정) */
class SkillsTest {
    final Balance b = Balance.defaults();

    Tower quiet(Career c) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        return new Tower(q, c, 1);
    }

    @Test
    void skillsNumberedInOrderWithoutSlowMotion() {
        assertEquals(31, Skills.ALL.size());
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < Skills.ALL.size(); i++) {
            Skills.Skill k = Skills.ALL.get(i);
            assertEquals(i + 1, k.id());
            assertTrue(keys.add(k.key()), "중복 " + k.key());
            assertFalse(k.nameKo().contains("슬로모션") || k.nameKo().contains("커피"), k.nameKo());
        }
        assertEquals("일괄 관제", Skills.byId(Skills.MASS).nameKo());
        assertEquals("비행기 이동 속도", Skills.byId(1).nameKo());
        assertEquals("하루 마감 보너스", Skills.byId(8).nameKo());
        assertEquals("안전 보험", Skills.byId(25).nameKo());
        assertEquals("긴급 경보 확장", Skills.byId(24).nameKo());
        assertEquals("언론 통제", Skills.byId(Skills.PRESS).nameKo());
    }

    @Test
    void everySkillAppliesWithoutError() {
        Career c = Career.start(1);
        for (Skills.Skill k : Skills.ALL) c.skills.put(k.id(), k.maxLevel());
        Stats s = Stats.of(b, c);
        assertTrue(s.runwayTime < b.runwayTime);
        assertTrue(s.inboundTime < b.inboundTime);
        assertEquals(b.emergencyAt + 9, s.emergencyAt, 1e-9);
        assertEquals(3, s.insurance);
        assertEquals(5, s.massLevel);
        assertEquals(2, s.algorithm);
        assertEquals(1, s.radar);
    }

    @Test
    void buyingCostsSpAndRespectsTierAndMax() {
        Career c = Career.start(1);
        c.sp = 100;
        Skills.Skill large = Skills.byId(2);                 // 국내 공항부터
        assertFalse(Skills.buy(b, c, large));
        c.tier = 1;
        assertTrue(Skills.buy(b, c, large));
        assertEquals(100 - large.cost(b, 0), c.sp);
        Skills.Skill radar = Skills.byId(27);
        assertTrue(Skills.buy(b, c, radar));
        assertFalse(Skills.buy(b, c, radar), "최대 1");
        assertEquals(-1, Skills.cost(b, c, radar));
    }

    @Test
    void movementSpeedShortensRunwayOccupancy() {
        Career c = Career.start(1);
        c.skills.put(1, 5);
        Tower t = quiet(c);
        Plane p = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(p.id(), 0);
        run(t, b.runwayTime * 0.6 + 0.1);
        assertEquals(Plane.State.DONE, p.state());
    }

    @Test
    void massClearanceHandlesEveryWaitingPlane() {
        Career c = Career.start(1);
        c.skills.put(Skills.MASS, 1);
        c.rep = 10;
        Tower t = quiet(c);
        for (int i = 0; i < 4; i++) { t.spawnLanding(PlaneType.SMALL, 40); t.spawnTakeoff(PlaneType.MEDIUM); }
        Plane busy = t.spawnTakeoff(PlaneType.SMALL);
        t.assign(busy.id(), 0);
        int gold = c.gold;
        assertEquals(8, t.massClearance());
        assertEquals(1, t.planes().size(), "점유 중인 비행기만 남는다");
        assertEquals(8, c.dayProcessed);
        assertEquals(18, c.rep);
        assertTrue(c.gold > gold);
        assertFalse(t.massReady(), "레벨 1: 하루 1회");
        assertEquals(-1, t.massClearance());
    }

    @Test
    void massClearanceCooldownAndUsesByLevel() {
        Career c = Career.start(1);
        c.skills.put(Skills.MASS, 2);                         // 100초, 하루 2회
        Tower t = quiet(c);
        assertTrue(t.massReady());
        t.massClearance();
        assertFalse(t.massReady());
        run(t, 99);
        assertFalse(t.massReady());
        run(t, 1.5);
        assertTrue(t.massReady());
        t.massClearance();
        run(t, 200);
        assertFalse(t.massReady(), "하루 2회");
        c.dayProcessed = c.target(b);
        c.advanceDay(b, t.stats());
        assertTrue(t.massReady(), "다음 날 초기화");
    }

    @Test
    void massClearanceNeedsTheSkill() {
        Tower t = quiet(Career.start(1));
        t.spawnTakeoff(PlaneType.SMALL);
        assertFalse(t.massReady());
        assertEquals(-1, t.massClearance());
    }

    @Test
    void earlyWarningShowsEmergencySooner() {
        Career c = Career.start(1);
        c.skills.put(24, 1);
        Tower t = quiet(c);
        Plane p = t.spawnLanding(PlaneType.SMALL, b.emergencyAt + 2);
        run(t, 0.1);
        assertTrue(p.emergency());
    }
}
