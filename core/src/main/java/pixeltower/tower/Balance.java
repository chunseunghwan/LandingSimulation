package pixeltower.tower;

/**
 * 밸런스 수치 전부 (요청서 v2 §3.4: JSON으로 분리). 기본값 = assets/data/balance.json과 같다 (테스트로 확인).
 * 시간은 모두 초. 등급 배열은 0 = 일반 공항 … 4 = 메가 허브.
 * libGDX Json이 public 필드에 바로 넣으므로 필드 이름이 곧 JSON 키다.
 */
public final class Balance {
    // 교통
    public double arrivalInterval = 10, arrivalJitter = 0.35, takeoffShare = 0.5, sortieMul = 0.8;
    public double inboundTime = 6, runwayTime = 4, fuelTime = 45, fuelJitter = 0.15;
    public double emergencyAt = 15, takeoffMaxWait = 60, lowFuelChance = 0.06, lowFuelTime = 20;
    public double goAroundFuelLoss = 8, staffDelay = 1.5;
    public double mediumShare = 0.35, largeShare = 0.15, cargoFuelMul = 1.5;
    // 골드
    public int goldSmall = 10, goldMedium = 14, goldLarge = 22, goldCargo = 8, rescueGold = 15;
    public double terminalGold = 0.2, terminalRep = 0.1, dutyFreeRep = 0.15;
    // 콤보·PERFECT
    public double comboWindow = 8, comboStep = 0.1, comboCap = 2.0, perfectTime = 3;
    public int perfectBonus = 5;
    // 평판
    public int repNormal = 1, repRescue = 5, repDivert = 10, repCancel = 3, repMistake = 15;
    public double demoteRepShare = 0.5;
    // 날짜
    public int dayTarget = 15, dayTargetStep = 5, spBase = 3, spPerExtra = 5;
    public double dayOverlaySeconds = 2.5;
    public int nightFromTier = 3;
    // 등급
    public String[] tierNames = {"일반 공항", "국내 공항", "국제 공항", "주요 거점 공항", "메가 허브"};
    public int[] tierRep = {0, 100, 1000, 10000, 100000};
    public int[] tierGold = {0, 500, 5000, 50000, 500000};
    public int[] tierRunways = {3, 5, 7, 9, 12};
    public double[] tierRepMul = {1, 3, 10, 30, 100};
    public double[] tierGoldMul = {1, 2.5, 6, 15, 40};
    // 상점 비용 = 기본값 × costEarly^min(N, costSoft) × costLate^max(0, N − costSoft)  (구간별 계단식, 등급과 무관)
    public double costEarly = 1.2, costLate = 1.6, takeoffRunwayDiscount = 0.6;
    public int costSoft = 4;
    public int costRunway = 120, costTerminal = 80, costDutyFree = 150, costStaff = 180, costSortie = 70;
    // 능력치 SP 비용 = 기본값 × skillEarly^min(N, skillSoft) × skillLate^max(0, N − skillSoft)
    public double skillEarly = 1.25, skillLate = 1.7;
    public int skillSoft = 2;
    public int maxTerminal = 10, maxDutyFree = 5, maxSortie = 6, staffWage = 15;
    // 일괄 관제 (레벨 1..5)
    public int[] massCooldown = {120, 100, 80, 60, 45};
    public int[] massUses = {1, 2, 2, 3, 3};
    // 긴급 유형·이벤트
    public double faultChance = 0.12, fireClose = 12, truckTime = 3, debrisAutoClear = 15;
    public double medicalBonusPerSecond = 2, vipWindow = 15;
    public int vipBonus = 60;
    public double eventGapMin = 50, eventGapMax = 110;
    public double rushLength = 40, rushMul = 1.6, fogLength = 45, fogPenalty = 1.5, windLength = 20, windChance = 0.9;

    public static Balance defaults() { return new Balance(); }

    public int tiers() { return tierNames.length; }
}
