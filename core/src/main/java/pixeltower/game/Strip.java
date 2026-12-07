package pixeltower.game;

import pixeltower.model.AirPlane;

/**
 * 스트립 보드의 한 장: 어떤 큐의 선두 비행기.
 * @param waited         도착 후 기다린 틱
 * @param reservedRunway 플레이어가 예약한 활주로 인덱스, 없으면 −1
 * @param warn           착륙기 연료 경고 (곧 긴급 선언)
 */
public record Strip(AirPlane plane, boolean landing, int waited, int reservedRunway, boolean warn) {}
