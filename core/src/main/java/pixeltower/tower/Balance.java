package pixeltower.tower;

/**
 * 밸런스 수치 전부 (요청서 v2 §3.4: JSON으로 분리). 기본값 = assets/data/balance.json과 같다 (테스트로 확인).
 * 시간은 모두 초. 등급 배열은 0 = 일반 공항 … 5 = 스페이스 공항.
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
    public int dayTarget = 15, dayTargetStep = 5;
    // 하루 SP (무사고 보너스 제외, 포화함수):
    //   상한(day) = spDayMin + (spDayMax − spDayMin) × (1 − e^(−(day−1)/spDayTau))       → 1일 3, 10일 약 12, 끝없이 가도 15
    //   성과     = spFloor + (1 − spFloor) × (1 − e^(−(추가 처리 / 목표) / spExtraSoft))  → 목표만 채우면 0.6, 목표의 2배면 약 0.95
    //   SP       = 상한 × 성과 × 성과 평가 배율 + 무사고 보너스
    public double spDayMin = 3, spDayMax = 15, spDayTau = 6, spFloor = 0.6, spExtraSoft = 0.5;
    public double dayOverlaySeconds = 2.5;
    public int nightFromTier = 3;
    // 등급
    public String[] tierNames = {"일반 공항", "국내 공항", "국제 공항", "허브 공항", "메가 허브", "스페이스 공항"};
    public int[] tierRep = {0, 100, 1000, 10000, 100000, 1000000};
    public int[] tierGold = {0, 500, 5000, 200000, 3000000, 40000000};
    public int[] tierRunways = {3, 5, 7, 9, 12, 15};
    public double[] tierRepMul = {1, 3, 10, 30, 100, 300};
    public double[] tierGoldMul = {1, 2.5, 6, 15, 40, 100};
    // 상점 비용 = 기본값 × costEarly^min(N, costSoft) × costLate^max(0, N − costSoft) × tierGoldMul[등급]  (구간별 계단식)
    public double costEarly = 1.2, costLate = 1.8;
    public int costSoft = 4;
    public int costRunway = 100, costTerminal = 60, costDutyFree = 120, costStaff = 150, costSortie = 50;
    // 고속 활주로: 점유 시간 ×fastRunwayTime, 가격 ×fastRunwayCost
    public double fastRunwayTime = 0.6, fastRunwayCost = 1.8;
    // 소티량은 상한이 없는 대신 costSoft 레벨 뒤로 sortieLate배씩, 등급 골드 배율도 곱한다
    public double sortieLate = 2.2;
    // 능력치 SP 비용 = 기본값 × skillEarly^min(N, skillSoft) × skillLate^max(0, N − skillSoft)
    public double skillEarly = 1.25, skillLate = 1.7;
    public int skillSoft = 2;
    public int maxTerminal = 10, maxDutyFree = 5, staffWage = 15;
    // 무사고 연속: 골드 +cleanGold × min(연속일, cleanGoldCap), 다음 날로 넘어갈 때 SP +min(연속일, cleanSpCap)
    public double cleanGold = 0.05;
    public int cleanGoldCap = 10, cleanSpCap = 5;
    // 무사고 평판: 다음 날로 넘어갈 때 cleanRep × min(연속일, cleanGoldCap) × 등급 평판 배율
    public double cleanRep = 3;
    // 외신 보도 (국제 공항부터): 평판 손실 ×foreignLossMul[등급], scrutinyTime초 동안 골드 ×scrutinyGold, 도착 간격 ×scrutinyInterval
    public double[] foreignLossMul = {1, 1, 1.5, 1.75, 2, 2.5};
    public double scrutinyTime = 30, scrutinyGold = 0.7, scrutinyInterval = 1.4;
    // 일괄 관제 (레벨 1..5)
    public int[] massCooldown = {120, 100, 80, 60, 45};
    public int[] massUses = {1, 2, 2, 3, 3};
    // 긴급 유형·이벤트
    public double faultChance = 0.12, fireClose = 12, truckTime = 3, debrisAutoClear = 15;
    public double medicalBonusPerSecond = 2, vipWindow = 15;
    public int vipBonus = 60, vipRep = 10;
    public double eventGapMin = 50, eventGapMax = 110;
    public double rushLength = 40, rushMul = 1.6, fogLength = 45, fogPenalty = 1.5, windLength = 20, windChance = 0.9;

    public static Balance defaults() { return new Balance(); }

    public int tiers() { return tierNames.length; }
}
