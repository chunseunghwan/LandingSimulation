package pixeltower.model;

/**
 * 활주로 하나의 구성.
 * @param canLand         일반 착륙 가능 여부 (false = 이륙 전용, 긴급 착륙만 가능)
 * @param landingQueues   착륙 큐 개수 (canLand=false면 0)
 * @param hasTakeoffQueue 이륙 큐 유무
 */
public record RunwaySpec(boolean canLand, int landingQueues, boolean hasTakeoffQueue) {
    public RunwaySpec {
        if (landingQueues < 0) throw new IllegalArgumentException("landingQueues < 0");
        if (!canLand && landingQueues > 0) throw new IllegalArgumentException("이륙 전용 활주로에는 착륙 큐가 없다");
    }
}
