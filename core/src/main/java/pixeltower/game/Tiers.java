package pixeltower.game;

import pixeltower.model.AirportConfig;
import pixeltower.model.RunwaySpec;

import java.util.ArrayList;
import java.util.List;

/** 공항 등급 6단계 (설계 §5.4): 활주로 수는 배경 그림과 같다 */
public final class Tiers {
    private Tiers() {}

    public static final int MAX = 6;
    private static final int[] RUNWAYS = {3, 3, 4, 5, 6, 8};
    private static final String[] NAMES = {"저급 공항", "일반 공항", "국내 공항", "국제 공항", "허브 공항", "메가 허브"};
    private static final String[] FILES = {"low", "general", "domestic", "intl", "hub", "megahub"};
    private static final int[] SORTIES = {0, 0, 800, 2500, 6000, 12000, 22000};
    /** 등급 기본 도착률 배율: 활주로가 늘어나는 만큼 교통도 늘어난다 (부하율 약 60% 유지) */
    private static final double[] TRAFFIC = {1.0, 1.15, 1.4, 1.75, 2.1, 2.8};

    public static int runways(int tier)       { return RUNWAYS[tier - 1]; }
    public static String nameKo(int tier)     { return NAMES[tier - 1]; }
    public static double trafficBase(int tier) { return TRAFFIC[tier - 1]; }

    public static String background(int tier, boolean night) {
        return "backgrounds/tier" + tier + "_" + FILES[tier - 1] + (night ? "_night" : "_day") + ".png";
    }

    /** 등급 1~2 = 과제 구성. 3 이상 = 마지막 활주로만 이륙 전용, 나머지 이착륙(착륙 큐 2) */
    public static AirportConfig config(int tier) {
        if (tier <= 2) return AirportConfig.assignment();
        List<RunwaySpec> r = new ArrayList<>();
        for (int i = 0; i < runways(tier) - 1; i++) r.add(new RunwaySpec(true, 2, true));
        r.add(new RunwaySpec(false, 0, true));
        return new AirportConfig(r);
    }

    /** tier 등급으로 올라가는 데 필요한 누적 처리 대수 (없는 등급은 MAX_VALUE) */
    public static int sortiesFor(int tier) { return tier >= 2 && tier <= MAX ? SORTIES[tier] : Integer.MAX_VALUE; }

    /** tier 등급이 되면 새로 생기는 것 (승급 컷신) */
    public static List<String> unlocks(int tier) {
        List<String> out = new ArrayList<>();
        if (tier > 1 && runways(tier) > runways(tier - 1)) out.add("활주로 " + runways(tier) + "개");
        out.add("교통량 ×" + TRAFFIC[tier - 1]);
        for (EmergencyType t : EmergencyType.values()) if (t.unlockTier() == tier && tier > 1) out.add("긴급: " + t.nameKo());
        for (ShiftEvents.Kind k : ShiftEvents.Kind.values()) if (k.unlockTier() == tier && tier > 1) out.add("이벤트: " + k.nameKo());
        for (Upgrade u : Upgrades.ALL) if (u.unlockTier() == tier && tier > 1) out.add("업그레이드: " + u.nameKo());
        if (tier == 5) out.add("야간 근무 (짝수 근무)");
        return out;
    }
}
