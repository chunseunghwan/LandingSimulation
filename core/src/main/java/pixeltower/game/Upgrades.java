package pixeltower.game;

import java.util.List;
import java.util.Map;

import static pixeltower.game.Upgrade.Category.*;

/** 업그레이드 30종 표와 Loadout 적용. 밸런스는 이 표만 고치면 된다 (설계 §5.3) */
public final class Upgrades {
    private Upgrades() {}

    public static final int EXPAND = 11;

    private static Upgrade u(int id, Upgrade.Category c, String name, String desc, String key, double per,
                             int cost, int max, int tier, String icon) {
        return new Upgrade(id, c, name, desc, key, per, cost, max, tier, "icons/upgrade_" + icon + ".png");
    }

    public static final List<Upgrade> ALL = List.of(
            u(1, TRAFFIC, "착륙기 유입 속도", "착륙기 도착 +0.12/틱", "landingRate", 0.12, 120, 5, 1, "traffic"),
            u(2, TRAFFIC, "이륙기 유입 속도", "이륙기 도착 +0.12/틱", "takeoffRate", 0.12, 120, 5, 1, "traffic"),
            u(3, TRAFFIC, "비행기당 수당", "모든 수당 +10%", "payout", 0.10, 150, 10, 1, "pay"),
            u(4, TRAFFIC, "대형기 유치", "대형기 비율 +5%p", "large", 0.05, 200, 5, 3, "large"),
            u(5, TRAFFIC, "VIP 전용 계약", "VIP 확률 +50%, 보너스 +50", "vip", 0.5, 300, 3, 4, "star"),
            u(6, TRAFFIC, "화물기 계약", "화물기 비율 +5%p (수당 낮음)", "cargo", 0.05, 150, 5, 2, "cargo"),
            u(7, CONTROLLER, "콤보 배율", "콤보 상한 +0.5", "comboCap", 0.5, 250, 4, 1, "combo"),
            u(8, TRAFFIC, "긴급 구조 보상", "긴급 보너스 +25%", "rescue", 0.25, 150, 5, 1, "fuel"),
            u(9, TRAFFIC, "야간 할증", "야간 근무 수당 +20%", "night", 0.20, 300, 5, 5, "night"),
            u(10, CONTROLLER, "성과 평가", "SP 배율 +10%", "sp", 0.10, 300, 5, 1, "star"),
            u(11, INFRA, "공항 확장", "다음 등급으로 승급", "expand", 1, 1000, 5, 1, "expand"),
            u(12, INFRA, "고속 탈출 유도로", "자동 관제 지연 −1틱", "autoDelay", 1, 400, 2, 1, "taxi"),
            u(13, INFRA, "대기 큐 확장", "긴급 카드 +1장, 콤보 시간 +1틱", "queue", 1, 200, 3, 1, "queue"),
            u(14, SAFETY, "활주로 청소팀", "잔해 자동 청소 −5틱", "debris", 5, 150, 3, 3, "runway"),
            u(15, INFRA, "계기착륙장치(ILS)", "안개 지연 −1틱", "fog", 1, 250, 2, 3, "radar"),
            u(16, INFRA, "방풍 설비", "측풍 폐쇄 확률 −30%", "wind", 0.3, 250, 3, 3, "wind"),
            u(17, INFRA, "터미널 확장", "이륙기 수당 +15%", "takeoffPay", 0.15, 200, 5, 2, "expand"),
            u(18, SAFETY, "연비 개선", "연료 부족 도착 −25%", "lowFuel", 0.25, 150, 4, 1, "fuel"),
            u(19, SAFETY, "연료 정책 강화", "착륙기 초기 연료 +3", "fuelAdd", 3, 200, 4, 1, "fuel"),
            u(20, SAFETY, "소방대", "화재 폐쇄 −3틱, 진화 −1틱", "fire", 3, 200, 3, 1, "fire"),
            u(21, SAFETY, "조류 퇴치반", "조류 충돌 −25%", "bird", 0.25, 200, 3, 3, "bird"),
            u(22, SAFETY, "정비 점검", "기체 결함 −25%", "mech", 0.25, 200, 3, 4, "wrench"),
            u(23, SAFETY, "긴급 유예", "긴급 카운트다운 +1", "grace", 1, 300, 3, 1, "shield"),
            u(24, CONTROLLER, "조기 경보", "연료 경고 범위 +2", "warn", 2, 120, 3, 1, "radar"),
            u(25, CONTROLLER, "슬로모션 지속", "슬로모션 +3초", "slowSec", 3, 150, 4, 1, "slowmo"),
            u(26, CONTROLLER, "커피 머신", "슬로모션 횟수 +1", "slowUses", 1, 250, 3, 1, "coffee"),
            u(27, CONTROLLER, "레이더", "스트립 보드 열당 +1장", "strips", 1, 300, 1, 1, "radar"),
            u(28, AUTOMATION, "자동 관제 알고리즘", "Baseline → LRU → 연료 우선", "algo", 1, 400, 2, 1, "algo"),
            u(29, AUTOMATION, "부관제사", "연료 부족 카드 자동 배정 (쿨다운 40−10틱)", "assistant", 10, 600, 3, 5, "assistant"),
            u(30, AUTOMATION, "자동 우회", "복행 연료 손실 −1", "goAround", 1, 300, 2, 1, "shield"));

    public static Upgrade byId(int id) { return ALL.get(id - 1); }

    /** 등급과 업그레이드 레벨로 근무 수치를 만든다 (레벨은 최대 레벨로 자른다) */
    public static Loadout apply(int tier, Map<Integer, Integer> levels) {
        Loadout l = Loadout.base();
        l.tier = tier;
        for (Upgrade u : ALL) {
            int lv = Math.min(u.maxLevel(), Math.max(0, levels.getOrDefault(u.id(), 0)));
            if (lv == 0) continue;
            double v = u.perLevel() * lv;
            int iv = (int) Math.round(v);
            switch (u.effectKey()) {
                case "landingRate" -> l.landingRateAdd += v;
                case "takeoffRate" -> l.takeoffRateAdd += v;
                case "payout" -> l.payoutMul += v;
                case "large" -> l.largeShare += v;
                case "vip" -> { l.vipChanceMul += v; l.vipBonus += 50 * lv; }
                case "cargo" -> l.cargoShare += v;
                case "comboCap" -> l.comboCap += v;
                case "rescue" -> l.rescueMul += v;
                case "night" -> l.nightMul += v;
                case "sp" -> l.spMul += v;
                case "expand" -> { }                       // 등급은 tier 인자
                case "autoDelay" -> l.autoDelay -= iv;
                case "queue" -> { l.skyCards += iv; l.comboWindow += iv; }
                case "debris" -> l.debrisAutoClear -= iv;
                case "fog" -> l.fogDelay = Math.max(0, l.fogDelay - iv);
                case "wind" -> l.windMul = Math.max(0, l.windMul - v);
                case "takeoffPay" -> l.takeoffPayoutMul += v;
                case "lowFuel" -> l.lowFuelMul = Math.max(0, l.lowFuelMul - v);
                case "fuelAdd" -> l.fuelAdd += iv;
                case "fire" -> { l.fireClose -= iv; l.truckTicks = Math.max(1, l.truckTicks - 1); }
                case "bird" -> l.birdMul = Math.max(0, l.birdMul - v);
                case "mech" -> l.mechMul = Math.max(0, l.mechMul - v);
                case "grace" -> l.grace += iv;
                case "warn" -> l.warnRange += iv;
                case "slowSec" -> l.slowmoSeconds += (float) v;
                case "slowUses" -> l.slowmoUses += iv;
                case "strips" -> l.stripsPerColumn += iv;
                case "algo" -> l.algorithm += iv;
                case "assistant" -> l.assistantCooldown = 40 - iv;
                case "goAround" -> l.goAroundFuel = Math.max(0, l.goAroundFuel - iv);
                default -> throw new IllegalStateException("알 수 없는 효과 " + u.effectKey());
            }
        }
        return l;
    }
}
