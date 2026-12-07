package pixeltower.game;

import java.util.*;

/**
 * 근무 중 이벤트 일정 (설계 §4.5). 근무 시작 때 정해지고 브리핑에서 예보로 보여 준다.
 * RUSH 40틱 도착량 ×1.4 (Shift.RUSH_MUL), CROSSWIND 활주로 하나 20틱 폐쇄, FOG 60틱 자동 관제 지연 증가, VIP 다음 착륙기가 VIP.
 */
public final class ShiftEvents {
    private ShiftEvents() {}

    public enum Kind {
        RUSH("러시아워", 40, 1), CROSSWIND("측풍", 20, 3), FOG("안개", 60, 3), VIP("VIP기", 1, 4);

        private final String nameKo;
        private final int length, unlockTier;
        Kind(String nameKo, int length, int unlockTier) { this.nameKo = nameKo; this.length = length; this.unlockTier = unlockTier; }
        public String nameKo()  { return nameKo; }
        public int length()     { return length; }
        public int unlockTier() { return unlockTier; }
    }

    /** @param runway 측풍이 닫을 활주로 인덱스 (그 밖은 −1) */
    public record Event(Kind kind, int start, int length, int runway) {
        public boolean activeAt(int tick) { return tick >= start && tick < start + length; }
    }

    public static List<Event> plan(Loadout l, Random rand, int shiftTicks, int runways) {
        int lo = l.tier <= 2 ? 1 : l.tier <= 4 ? 2 : 3;
        int n = lo + rand.nextInt(2);
        List<Kind> kinds = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        for (Kind k : Kind.values())
            if (k.unlockTier <= l.tier) { kinds.add(k); weights.add(k == Kind.VIP ? l.vipChanceMul : 1.0); }
        double total = weights.stream().mapToDouble(Double::doubleValue).sum();
        List<Event> out = new ArrayList<>();
        int latest = Math.max(30, shiftTicks - 60);
        for (int i = 0; i < n; i++) {
            double x = rand.nextDouble() * total;
            Kind k = kinds.get(kinds.size() - 1);
            for (int j = 0; j < kinds.size(); j++) { x -= weights.get(j); if (x < 0) { k = kinds.get(j); break; } }
            int start = 30 + rand.nextInt(latest - 30 + 1);
            out.add(new Event(k, start, k.length, k == Kind.CROSSWIND ? rand.nextInt(runways) : -1));
        }
        out.sort(Comparator.comparingInt(Event::start));
        return List.copyOf(out);
    }
}
