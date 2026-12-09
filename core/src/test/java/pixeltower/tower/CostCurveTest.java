package pixeltower.tower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 구간별 계단식 비용: 초반 몇 레벨은 싸게(×1.2), 그 뒤로는 가파르게(×1.6) */
class CostCurveTest {
    final Balance b = Balance.defaults();

    @Test
    void earlyLevelsAreCheapLaterLevelsSteep() {
        double c0 = Curve.cost(100, 0, b.costEarly, b.costLate, b.costSoft);
        double c1 = Curve.cost(100, 1, b.costEarly, b.costLate, b.costSoft);
        assertEquals(100, c0, 1e-9);
        assertEquals(120, c1, 1e-9);
        int k = b.costSoft;
        double before = Curve.cost(100, k, b.costEarly, b.costLate, b.costSoft);
        double after = Curve.cost(100, k + 1, b.costEarly, b.costLate, b.costSoft);
        assertEquals(b.costLate, after / before, 1e-9);
        assertTrue(Curve.cost(100, k + 4, b.costEarly, b.costLate, b.costSoft) > 10 * c0, "후반은 벽");
    }

    @Test
    void shopPricesFollowTheCurveTimesTierGold() {
        Career c = Career.start(1);
        c.gold = 1_000_000;
        int first = Shop.cost(b, c, Shop.Item.TERMINAL);
        assertEquals(b.costTerminal, first);
        Shop.buy(b, c, Shop.Item.TERMINAL);
        assertEquals(Math.round(b.costTerminal * b.costEarly), Shop.cost(b, c, Shop.Item.TERMINAL));
        int beforePromote = Shop.cost(b, c, Shop.Item.TERMINAL);
        c.tier = 2;
        assertEquals(Math.round(beforePromote * b.tierGoldMul[2]), Shop.cost(b, c, Shop.Item.TERMINAL), 1, "등급 골드 배율만큼 비싸진다");
    }

    @Test
    void firstSkillLevelsCostOneOrTwoSp() {
        Career c = Career.start(1);
        for (Skills.Skill k : Skills.ALL) assertTrue(Skills.cost(b, c, k) <= 2, k.nameKo() + " " + Skills.cost(b, c, k));
    }
}
