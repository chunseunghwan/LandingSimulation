package pixeltower.game;

import pixeltower.model.AirportConfig;
import pixeltower.policy.BaselinePolicy;
import pixeltower.policy.FuelPriorityPolicy;
import pixeltower.policy.LruPolicy;
import pixeltower.policy.SchedulingPolicy;

/**
 * 한 근무의 수치 묶음: 등급과 업그레이드가 채우고 Shift가 읽는다.
 * 값이 많고 업그레이드마다 몇 개씩 바꾸므로 public 필드로 둔다 (기본값 = 업그레이드 없는 저급 공항).
 */
public final class Loadout {
    /** 공항 등급 1..6 */
    public int tier = 1;
    /** 자동 관제 알고리즘 1 Baseline / 2 LRU / 3 연료 우선 */
    public int algorithm = 1;
    /** 자동 관제가 손대기 전에 기다리는 틱 */
    public int autoDelay = 4;
    public double payoutMul = 1.0, takeoffPayoutMul = 1.0;
    public double comboCap = 2.0;
    /** 콤보가 유지되는 틱 (직접 처리할 때마다 다시 참) */
    public int comboWindow = 6;
    public double rescueMul = 1.0;
    /** 스트립 보드 열당 표시 수 */
    public int stripsPerColumn = 3;
    /** 하늘 줄 긴급 카드 표시 수 */
    public int skyCards = 3;
    /** 복행 시 제한 시간 손실 */
    public int goAroundFuel = 2;
    /** 착륙 스트립 연료 경고: 제한 시간 ≤ 긴급 임계값 + warnRange */
    public int warnRange = 3;

    // ── 긴급 유형·사건 ──
    /** 틱마다 대기 착륙기 하나가 (연료 부족 외) 긴급을 일으킬 확률 */
    public double typeChance = 0.008;
    /** 화재 폐쇄 틱, 소방차 진화 틱, 잔해 자동 청소 틱 */
    public int fireClose = 14, truckTicks = 3, debrisAutoClear = 20;
    /** 유형별 발생 비중 배율 (조류 퇴치반·정비 점검) */
    public double birdMul = 1, mechMul = 1;
    /** 긴급 카운트다운 추가 틱 (긴급 유예) */
    public int grace = 0;

    // ── 이벤트 ──
    /** 측풍이 실제로 활주로를 닫을 확률 (방풍 설비로 감소) */
    public double windMul = 1;
    /** 안개 중 자동 관제 추가 지연 (ILS로 감소) */
    public int fogDelay = 2;
    public double vipChanceMul = 1;
    public int vipBonus = 100;

    // ── 보조 조작 ──
    public int slowmoUses = 1;
    public float slowmoSeconds = 8;

    public static Loadout base() { return new Loadout(); }

    /** 등급의 활주로 구성 */
    public AirportConfig config() { return AirportConfig.assignment(); }

    public SchedulingPolicy policy() {
        return switch (algorithm) {
            case 2 -> new LruPolicy();
            case 3 -> new FuelPriorityPolicy();
            default -> new BaselinePolicy();
        };
    }
}
