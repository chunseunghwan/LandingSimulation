package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static pixeltower.tower.TowerTest.run;

/** 직원이 처리한 비행기는 따로 콤보. 상한은 1배에서 복지(#26) 레벨당 +0.25, 최대 2배 */
class StaffComboTest {
    final Balance b = Balance.defaults();

    Tower staffed(int welfare) {
        Balance q = Balance.defaults();
        q.arrivalInterval = 1e9;
        q.eventGapMin = q.eventGapMax = 1e9;
        Career c = Career.start(1);
        c.staff = 1;
        c.skills.put(26, welfare);
        Tower t = new Tower(q, c, 1);
        for (int i = 0; i < 15; i++) {                  // 하나씩 도착 → 직원이 연달아 처리
            t.spawnTakeoff(PlaneType.SMALL);
            run(t, b.runwayTime + b.staffDelay + 0.3);
        }
        return t;
    }

    @Test
    void withoutWelfareStaffHasNoCombo() {
        Tower t = staffed(0);
        assertTrue(t.staffCombo() > 5);
        assertEquals(1.0, t.staffComboMultiplier(), 1e-9);
        assertEquals(0, t.combo(), "플레이어 콤보와 따로");
    }

    @Test
    void welfareRaisesStaffComboCapToTwo() {
        assertEquals(1.5, staffed(2).staffComboMultiplier(), 1e-9);
        assertEquals(2.0, staffed(4).staffComboMultiplier(), 1e-9);
        assertEquals(4, Skills.byId(26).maxLevel());
    }

    @Test
    void welfareStillCutsWages() {
        Career c = Career.start(1);
        c.skills.put(26, 2);
        assertEquals(1 - 2 * Skills.byId(26).perLevel(), Stats.of(b, c).wageMul, 1e-9);
        assertEquals(b.staffDelay, Stats.of(b, c).staffDelay, 1e-9, "반응 효과는 콤보로 바뀌었다");
    }
}
