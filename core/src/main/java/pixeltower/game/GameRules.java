package pixeltower.game;

/**
 * 한 근무의 수치 묶음 (나중에 data 파일·업그레이드가 바꿀 값들).
 * @param shiftTicks     한 근무 길이 (틱 = 게임 내 1분)
 * @param tickSeconds    1틱의 실시간 길이 (초)
 * @param declareAt      착륙 대기기의 남은 제한 시간이 이 값 이하면 긴급 카드가 된다
 * @param landingRate    틱당 평균 착륙기 도착 수 (포아송)
 * @param takeoffRate    틱당 평균 이륙기 도착 수 (포아송)
 * @param minLimit       일반 착륙기 연료(= 제한 시간) 최솟값
 * @param maxLimit       일반 착륙기 연료 최댓값
 * @param lowFuelChance  착륙기가 연료 부족 상태로 도착할 확률
 * @param lowFuelMin     연료 부족 착륙기 연료 최솟값
 * @param lowFuelMax     연료 부족 착륙기 연료 최댓값
 * @param emergencyBonus 긴급 착륙 성공 시 기본 수당에 더하는 코인
 * @param startHour      근무 시작 시각 (시)
 */
public record GameRules(int shiftTicks, float tickSeconds, int declareAt, double landingRate, double takeoffRate,
                        int minLimit, int maxLimit, double lowFuelChance, int lowFuelMin, int lowFuelMax,
                        int emergencyBonus, int startHour) {

    /** 기본 근무: 활주로 용량 틱당 3에 부하 1.8 (약 60%) */
    public static GameRules base() {
        // minLimit 24: 느린 자동 관제(지연 4틱)에서도 긴급만 처리하는 플레이어의 근무당 긴급이 약 8건이 되도록 (16이면 14건)
        return new GameRules(360, 0.75f, 8, 0.9, 0.9, 24, 48, 0.015, 9, 12, 20, 8);
    }
}
