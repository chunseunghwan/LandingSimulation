package pixeltower.tower;

import java.util.List;

/**
 * 능력치 31종 (요청서 v2 §6 30종 + #31 언론 통제). SP로 산다. 비용 = 구간별 계단식 곡선 (Balance.skill*, 반올림).
 * unlockTier = 이 등급(0 = 일반 공항)부터 살 수 있다.
 */
public final class Skills {
    private Skills() {}

    public enum Category {
        TRAFFIC("교통·수익"), INFRA("인프라"), SAFETY("안전"), CONTROLLER("관제사"), AUTOMATION("자동화");
        private final String nameKo;
        Category(String n) { nameKo = n; }
        public String nameKo() { return nameKo; }
    }

    public record Skill(int id, Category category, String nameKo, String descKo, String key, double perLevel,
                        int baseCost, int maxLevel, int unlockTier, String icon) {
        public int cost(Balance b, int level) {
            return (int) Math.max(1, Math.round(Curve.cost(baseCost, level, b.skillEarly, b.skillLate, b.skillSoft)));
        }
    }

    public static final int MASS = 11, PRESS = 31;

    private static Skill s(int id, Category c, String name, String desc, String key, double per, int cost,
                           int max, int tier, String icon) {
        return new Skill(id, c, name, desc, key, per, cost, max, tier, "icons/upgrade_" + icon + ".png");
    }

    public static final List<Skill> ALL = List.of(
            s(1, Category.TRAFFIC, "비행기 이동 속도", "이동·이착륙 시간 −8%", "speed", 0.08, 2, 5, 0, "traffic"),
            s(2, Category.TRAFFIC, "대형기 유치", "대형기 비율 +5%p", "large", 0.05, 2, 5, 1, "large"),
            s(3, Category.TRAFFIC, "비행기당 수당", "모든 골드 +10%", "payout", 0.10, 1, 10, 0, "pay"),
            s(4, Category.TRAFFIC, "화물기 계약", "화물기 +5%p (연료 넉넉)", "cargo", 0.05, 1, 5, 0, "cargo"),
            s(5, Category.TRAFFIC, "VIP 전용 계약", "VIP 확률 +50%, 보너스 +30", "vip", 0.5, 2, 3, 2, "star"),
            s(6, Category.CONTROLLER, "콤보 배율", "콤보 상한 +0.5", "comboCap", 0.5, 2, 4, 0, "combo"),
            s(7, Category.TRAFFIC, "긴급 구조 보상", "긴급 구조 골드 +25%", "rescue", 0.25, 1, 5, 0, "fuel"),
            s(8, Category.TRAFFIC, "하루 마감 보너스", "다음 날로 넘어갈 때 골드 +60", "dayEnd", 60, 2, 5, 0, "pay"),
            s(9, Category.TRAFFIC, "야간 할증", "야간 골드 +20%", "night", 0.20, 2, 5, 3, "night"),
            s(10, Category.CONTROLLER, "성과 평가", "하루 SP +20%", "sp", 0.20, 2, 5, 0, "star"),
            s(11, Category.CONTROLLER, "일괄 관제", "모든 대기기를 한 번에 처리 (Space)", "mass", 1, 2, 5, 0, "expand"),
            s(12, Category.INFRA, "고속 탈출 유도로", "활주로 점유 −0.3초", "exit", 0.3, 2, 3, 0, "taxi"),
            s(13, Category.CONTROLLER, "관제 집중", "콤보 유지 시간 +2초", "comboWindow", 2, 1, 3, 0, "combo"),
            s(14, Category.INFRA, "활주로 청소팀", "잔해 자동 청소 −4초", "debris", 4, 2, 3, 1, "runway"),
            s(15, Category.INFRA, "계기착륙장치(ILS)", "안개 지연 −0.5초", "fog", 0.5, 2, 3, 1, "radar"),
            s(16, Category.INFRA, "방풍 설비", "측풍 폐쇄 확률 −30%", "wind", 0.3, 2, 3, 1, "wind"),
            s(17, Category.INFRA, "게이트 확장", "이륙기 최대 대기 +10초", "gate", 10, 1, 3, 0, "expand"),
            s(18, Category.SAFETY, "연비 개선", "연료 부족 도착 −25%", "lowFuel", 0.25, 1, 4, 0, "fuel"),
            s(19, Category.SAFETY, "연료 정책 강화", "착륙기 연료 +5초", "fuelAdd", 5, 2, 4, 0, "fuel"),
            s(20, Category.SAFETY, "소방대", "화재 폐쇄 −3초, 출동 −0.7초", "fire", 3, 2, 3, 1, "fire"),
            s(21, Category.SAFETY, "조류 퇴치반", "조류 충돌 −25%", "bird", 0.25, 2, 3, 1, "bird"),
            s(22, Category.SAFETY, "정비 점검", "기체 결함 −25%", "mech", 0.25, 2, 3, 2, "wrench"),
            s(23, Category.SAFETY, "긴급 유예", "긴급 선언 때 남은 시간 +3초", "grace", 3, 2, 3, 0, "shield"),
            s(24, Category.CONTROLLER, "긴급 경보 확장", "긴급 표시 시점 +3초", "warn", 3, 1, 3, 0, "radar"),
            s(25, Category.SAFETY, "안전 보험", "하루 1회 평판 감소를 막음", "insurance", 1, 2, 3, 0, "shield"),
            s(26, Category.AUTOMATION, "복지", "급여 −15%, 직원 콤보 상한 +0.25", "welfare", 0.15, 2, 4, 0, "coffee"),
            s(27, Category.CONTROLLER, "레이더", "미니맵 표시", "radar", 1, 2, 1, 0, "radar"),
            s(28, Category.AUTOMATION, "자동 관제 알고리즘", "직원: FIFO → LRU → 연료 우선", "algo", 1, 2, 2, 0, "algo"),
            s(29, Category.AUTOMATION, "직원 교육", "직원 반응 −0.3초", "training", 0.3, 2, 3, 0, "assistant"),
            s(30, Category.SAFETY, "자동 우회", "복행 연료 손실 −3초", "goAround", 3, 1, 2, 0, "shield"),
            s(31, Category.CONTROLLER, "언론 통제", "하루 1회 사고를 기록에서 지움", "press", 1, 2, 3, 0, "shield"));

    public static Skill byId(int id) { return ALL.get(id - 1); }

    /** SP 비용, 최대 레벨이면 −1 */
    public static int cost(Balance b, Career c, Skill s) {
        int lv = c.skill(s.id());
        return lv >= s.maxLevel() ? -1 : s.cost(b, lv);
    }

    public static boolean canBuy(Balance b, Career c, Skill s) {
        int cost = cost(b, c, s);
        return cost >= 0 && c.tier >= s.unlockTier() && c.sp >= cost;
    }

    public static boolean buy(Balance b, Career c, Skill s) {
        if (!canBuy(b, c, s)) return false;
        c.sp -= cost(b, c, s);
        c.skills.merge(s.id(), 1, Integer::sum);
        return true;
    }
}
