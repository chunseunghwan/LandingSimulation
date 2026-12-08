package pixeltower.tower;

/**
 * 골드 상점 (요청서 v2 §4.1·§5). 비용 = 구간별 계단식 곡선(Curve). 등급과 무관해서 승급 직후에는
 * 수입이 뛰어 여러 개를 한꺼번에 산다(계단), 그 뒤로는 가파른 비용이 벽이 된다.
 * 승급은 평판(소모 안 함) + 골드(소모).
 */
public final class Shop {
    private Shop() {}

    public enum Item {
        RUNWAY("활주로", "활주로 +1"),
        RUNWAY_FAST("고속 활주로", "활주로 +1, 이착륙 40% 빠름"),
        TERMINAL("공항 시설 확대", "골드 +20%, 평판 획득 +10%"),
        DUTY_FREE("면세점", "평판 획득 +15%"),
        STAFF("직원 고용", "활주로 1개 자동 처리 (급여/일)"),
        SORTIE("소티량 증가", "비행기 도착 간격 ×0.8"),
        PROMOTE("공항 승급", "다음 등급으로");

        private final String nameKo, descKo;
        Item(String n, String d) { nameKo = n; descKo = d; }
        public String nameKo() { return nameKo; }
        public String descKo() { return descKo; }
    }

    /** 살 수 없는 이유 */
    public enum Block { NONE, GOLD, REP, MAX }

    /** 지금 레벨 (활주로는 처음 2개를 뺀 구매 수) */
    public static int level(Career c, Item i) {
        return switch (i) {
            case RUNWAY, RUNWAY_FAST -> c.runways.size() - 2;
            case TERMINAL -> c.terminal;
            case DUTY_FREE -> c.dutyFree;
            case STAFF -> c.staff;
            case SORTIE -> c.sortie;
            case PROMOTE -> c.tier;
        };
    }

    public static int cost(Balance b, Career c, Item i) {
        if (i == Item.PROMOTE) return c.maxTier(b) ? 0 : b.tierGold[c.tier + 1];
        int base = switch (i) {
            case RUNWAY -> b.costRunway;
            case RUNWAY_FAST -> (int) Math.round(b.costRunway * b.fastRunwayCost);
            case TERMINAL -> b.costTerminal;
            case DUTY_FREE -> b.costDutyFree;
            case STAFF -> b.costStaff;
            case SORTIE -> b.costSortie;
            default -> 0;
        };
        if (i == Item.SORTIE)                          // 상한이 없으니 등급 배율을 곱해 벽을 유지
            return (int) Math.round(Curve.cost(base, level(c, i), b.costEarly, b.sortieLate, b.costSoft) * b.tierGoldMul[c.tier]);
        return (int) Math.round(Curve.cost(base, level(c, i), b.costEarly, b.costLate, b.costSoft));
    }

    public static Block block(Balance b, Career c, Item i) {
        boolean max = switch (i) {
            case RUNWAY, RUNWAY_FAST -> c.runways.size() >= b.tierRunways[c.tier];
            case TERMINAL -> c.terminal >= b.maxTerminal;
            case DUTY_FREE -> c.dutyFree >= b.maxDutyFree;
            case STAFF -> c.staff >= c.openRunways(b);
            case SORTIE -> false;                         // 상한 없음 (비용 곡선이 벽)
            case PROMOTE -> c.maxTier(b);
        };
        if (max) return Block.MAX;
        if (i == Item.PROMOTE && c.rep < b.tierRep[c.tier + 1]) return Block.REP;
        return c.gold >= cost(b, c, i) ? Block.NONE : Block.GOLD;
    }

    public static boolean canBuy(Balance b, Career c, Item i) { return block(b, c, i) == Block.NONE; }

    /** 산다. 엔진에 반영하려면 Tower.refresh() */
    public static boolean buy(Balance b, Career c, Item i) {
        if (!canBuy(b, c, i)) return false;
        c.gold -= cost(b, c, i);
        switch (i) {
            case RUNWAY -> c.runways.add(false);
            case RUNWAY_FAST -> c.runways.add(true);
            case TERMINAL -> c.terminal++;
            case DUTY_FREE -> c.dutyFree++;
            case STAFF -> c.staff++;
            case SORTIE -> c.sortie++;
            case PROMOTE -> { c.tier++; c.bestTier = Math.max(c.bestTier, c.tier); }
        }
        return true;
    }
}
