package pixeltower.tower;

/** Balance + 커리어(능력치·시설) → 실제로 쓰는 수치. 능력치를 사면 다시 만든다 */
public final class Stats {
    public double interval, inboundTime, runwayTime, fuelAdd, emergencyAt, takeoffMaxWait, lowFuelChance;
    public double goAroundLoss, staffDelay, grace;
    public double goldMul, rescueMul, nightMul, comboCap, comboWindow, spMul, wageMul, dayEndBonus;
    public double largeShare, cargoShare, vipMul, vipBonus;
    public double debrisClear, fogPenalty, windChance, fireClose, truckTime, birdMul, mechMul;
    public double staffComboCap = 1;
    public int insurance, massLevel, algorithm, radar, press;

    public static Stats of(Balance b, Career c) {
        Stats s = new Stats();
        s.interval = b.arrivalInterval * Math.pow(b.sortieMul, c.sortie);
        s.inboundTime = b.inboundTime;
        s.runwayTime = b.runwayTime;
        s.emergencyAt = b.emergencyAt;
        s.takeoffMaxWait = b.takeoffMaxWait;
        s.lowFuelChance = b.lowFuelChance;
        s.goAroundLoss = b.goAroundFuelLoss;
        s.staffDelay = b.staffDelay;
        s.goldMul = 1 + b.terminalGold * c.terminal;
        s.rescueMul = 1;
        s.comboCap = b.comboCap;
        s.comboWindow = b.comboWindow;
        s.spMul = 1;
        s.wageMul = 1;
        s.largeShare = b.largeShare;
        s.vipMul = 1;
        s.vipBonus = b.vipBonus;
        s.debrisClear = b.debrisAutoClear;
        s.fogPenalty = b.fogPenalty;
        s.windChance = b.windChance;
        s.fireClose = b.fireClose;
        s.truckTime = b.truckTime;
        s.birdMul = 1;
        s.mechMul = 1;
        double speed = 0, payout = 0;
        for (Skills.Skill k : Skills.ALL) {
            int lv = Math.min(k.maxLevel(), c.skill(k.id()));
            if (lv <= 0) continue;
            double v = k.perLevel() * lv;
            switch (k.key()) {
                case "speed" -> speed += v;
                case "large" -> s.largeShare += v;
                case "payout" -> payout += v;
                case "cargo" -> s.cargoShare += v;
                case "vip" -> { s.vipMul += v; s.vipBonus += 30 * lv; }
                case "comboCap" -> s.comboCap += v;
                case "rescue" -> s.rescueMul += v;
                case "dayEnd" -> s.dayEndBonus += v;
                case "night" -> s.nightMul += v;
                case "sp" -> s.spMul += v;
                case "mass" -> s.massLevel = lv;
                case "exit" -> s.runwayTime -= v;
                case "comboWindow" -> s.comboWindow += v;
                case "debris" -> s.debrisClear = Math.max(2, s.debrisClear - v);
                case "fog" -> s.fogPenalty = Math.max(0, s.fogPenalty - v);
                case "wind" -> s.windChance = Math.max(0, s.windChance - v);
                case "gate" -> s.takeoffMaxWait += v;
                case "lowFuel" -> s.lowFuelChance = Math.max(0, s.lowFuelChance * (1 - v));
                case "fuelAdd" -> s.fuelAdd += v;
                case "fire" -> { s.fireClose = Math.max(3, s.fireClose - v); s.truckTime = Math.max(1, s.truckTime - 0.7 * lv); }
                case "bird" -> s.birdMul = Math.max(0, 1 - v);
                case "mech" -> s.mechMul = Math.max(0, 1 - v);
                case "grace" -> s.grace += v;
                case "warn" -> s.emergencyAt += v;
                case "insurance" -> s.insurance = lv;
                case "welfare" -> { s.wageMul = Math.max(0, 1 - v); s.staffComboCap = 1 + 0.25 * lv; }
                case "press" -> s.press = lv;
                case "radar" -> s.radar = lv;
                case "algo" -> s.algorithm = lv;
                case "training" -> s.staffDelay -= v;
                case "goAround" -> s.goAroundLoss = Math.max(0, s.goAroundLoss - v);
                default -> throw new IllegalStateException("알 수 없는 능력치 " + k.key());
            }
        }
        double speedMul = Math.max(0.3, 1 - speed);
        s.inboundTime *= speedMul;
        s.runwayTime = Math.max(1, s.runwayTime * speedMul);
        s.staffDelay = Math.max(0.2, s.staffDelay);
        s.goldMul *= 1 + payout;
        return s;
    }
}
