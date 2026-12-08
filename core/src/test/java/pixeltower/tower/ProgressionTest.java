package pixeltower.tower;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 밸런스: 사람 손 속도 봇으로 커리어 전체를 돌려 본다.
 * 하루는 3~5분, 첫 승급은 몇 날 안에, 메가 허브는 수십 시간이 아닌 범위여야 한다.
 */
class ProgressionTest {
    static final double REACTION = 1.2;     // 봇이 한 번 조작하는 간격(초)

    /** 손 속도 봇: REACTION초마다 가장 급한 비행기 하나를 쓸 수 있는 빈 활주로에 보낸다 */
    static void act(Tower t) {
        Plane best = null;
        for (Plane p : t.planes())
            if (p.waiting() && p.state() != Plane.State.INBOUND && (best == null || t.timeLeft(p) < t.timeLeft(best))) best = p;
        if (best == null) return;
        for (int r = 0; r < t.runways().size(); r++)
            if (t.usable(best, r) && t.runwayFree(r)) { t.assign(best.id(), r); return; }
        for (Runway rw : t.runways()) {               // 불·잔해 처리
            if (rw.fire() > 0) t.dispatchTruck(rw.index());
            while (rw.debris() > 0) t.clearDebris(rw.index());
        }
    }

    /** 욕심 많은 구매: 승급 > 직원 > 소티량 > 면세점 > 시설 > 활주로, 능력치는 싼 것부터 */
    /** 골드로 산 개수를 돌려준다 (능력치는 매일 SP로 조금씩 사므로 세지 않는다) */
    static int shop(Balance b, Career c) {
        int count = 0;
        boolean bought = true;
        while (bought) {
            bought = false;
            for (Shop.Item i : new Shop.Item[]{Shop.Item.PROMOTE, Shop.Item.STAFF, Shop.Item.SORTIE, Shop.Item.DUTY_FREE,
                    Shop.Item.TERMINAL, Shop.Item.RUNWAY})
                if (Shop.buy(b, c, i)) { bought = true; count++; break; }
        }
        bought = true;
        while (bought) {
            bought = false;
            Skills.Skill cheapest = null;
            for (Skills.Skill k : Skills.ALL)
                if (Skills.canBuy(b, c, k) && (cheapest == null || Skills.cost(b, c, k) < Skills.cost(b, c, cheapest))) cheapest = k;
            if (cheapest != null) bought = Skills.buy(b, c, cheapest);
        }
        return count;
    }

    /** buysAfterPromotion = 승급한 날의 평균 구매 수, buysOther = 나머지 날의 평균 (계단식 성장 확인) */
    record Result(int[] dayReached, double[] hoursReached, double avgDayMinutes, int demotions,
                  double buysAfterPromotion, double buysOther) {}

    static Result career(long seed, int maxDays) {
        Balance b = Balance.defaults();
        Career c = Career.start(seed);
        int[] day = new int[b.tiers()];
        double[] hours = new double[b.tiers()];
        Arrays.fill(day, -1);
        Arrays.fill(hours, -1);
        day[0] = 1; hours[0] = 0;
        double total = 0, dayTotal = 0;
        int days = 0, demotions = 0, lastTier = 0, promoDays = 0, otherDays = 0, promoBuys = 0, otherBuys = 0;
        while (c.day <= maxDays && c.tier < b.tiers() - 1) {
            Tower t = new Tower(b, c, seed * 1000 + c.day);
            double clock = 0, next = 0;
            while (!c.canAdvance(b) && clock < 3600) {
                if (clock >= next) { act(t); next += REACTION; }
                if (t.massReady() && t.planes().size() >= 6) t.massClearance();
                t.update(0.1);
                clock += 0.1;
                if (c.tier < lastTier) demotions++;
                lastTier = c.tier;
            }
            total += clock;
            dayTotal += clock;
            days++;
            if (!c.canAdvance(b)) break;
            c.advanceDay(b, Stats.of(b, c));
            int tierBefore = c.tier;
            int n = shop(b, c);
            if (c.tier > tierBefore) n += shop(b, c);          // 승급 직후 한 번 더 둘러본다
            if (c.tier > tierBefore) { promoDays++; promoBuys += n; } else { otherDays++; otherBuys += n; }
            if (c.tier > lastTier) lastTier = c.tier;
            if (day[c.tier] < 0) { day[c.tier] = c.day; hours[c.tier] = total / 3600; }
        }
        return new Result(day, hours, dayTotal / Math.max(1, days) / 60, demotions,
                promoBuys / (double) Math.max(1, promoDays), otherBuys / (double) Math.max(1, otherDays));
    }

    @Test
    void firstDayTakesAFewMinutes() {
        Balance b = Balance.defaults();
        Career c = Career.start(7);
        Tower t = new Tower(b, c, 7);
        double clock = 0, next = 0;
        while (!c.canAdvance(b) && clock < 900) {
            if (clock >= next) { act(t); next += REACTION; }
            t.update(0.1);
            clock += 0.1;
        }
        assertTrue(clock >= 120 && clock <= 300, "Day 1 " + clock + "초");
        assertTrue(c.rep > 0);
    }

    @Test
    void careerProgressesAtAReasonablePace() {
        Result r = career(3, 400);
        String info = "도달 날짜 " + Arrays.toString(r.dayReached()) + " 시간 " + Arrays.toString(r.hoursReached())
                + " 하루 평균 " + String.format("%.1f", r.avgDayMinutes()) + "분"
                + " 구매(승급한 날 " + String.format("%.1f", r.buysAfterPromotion()) + " / 다른 날 " + String.format("%.1f", r.buysOther()) + ")";
        System.out.println(info);
        assertTrue(r.dayReached()[1] > 0 && r.dayReached()[1] <= 10, "국내 공항: " + info);
        assertTrue(r.dayReached()[4] > 0, "메가 허브 도달: " + info);
        assertTrue(r.hoursReached()[4] >= 0.4 && r.hoursReached()[4] <= 12, "메가 허브까지 시간 (최적 봇 0.4~12시간): " + info);
        assertTrue(r.dayReached()[5] > r.dayReached()[4], "스페이스 공항 도달: " + info);
        assertTrue(r.avgDayMinutes() >= 1 && r.avgDayMinutes() <= 6, "하루 1~6분 (소티량 상한 없음 → 소티량을 사면 짧아진다): " + info);
        assertTrue(r.buysAfterPromotion() >= 2 * r.buysOther(), "계단식: 승급 직후 몰아서 산다 " + info);
    }
}
