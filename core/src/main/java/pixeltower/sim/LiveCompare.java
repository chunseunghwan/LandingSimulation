package pixeltower.sim;

import pixeltower.model.AirPort;
import pixeltower.model.ArrivalPlan;
import pixeltower.model.Statistics;
import pixeltower.policy.BaselinePolicy;
import pixeltower.policy.LruPolicy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 같은 도착으로 Baseline 공항과 LRU 공항을 한 단위 시간씩 나란히 진행 (libGDX 비의존).
 * 과제 출력과 같은 규칙: 1~steps 시간 동안 도착, 그 뒤에는 남은 비행기를 모두 처리할 때까지.
 */
public class LiveCompare {
    static final int MAX_PER_STEP = 3;

    private final ArrivalPlan plan;
    private final AirPort left, right;
    private final QueueHistory leftHistory = new QueueHistory(), rightHistory = new QueueHistory();
    private boolean leftStepped, rightStepped;   // 마지막 step()에서 진행했는지 (끝난 쪽은 사건 없음)
    private int now;

    public LiveCompare(long seed, int steps) {
        plan = ArrivalPlan.forSteps(seed, steps, MAX_PER_STEP);
        left = new AirPort(plan, new BaselinePolicy());
        right = new AirPort(plan, new LruPolicy());
    }

    private boolean done(AirPort ap) {
        return ap.getNow() >= plan.lastTime() && ap.isIdle()
                || ap.getNow() >= plan.lastTime() + SimulationReport.DRAIN_CAP;
    }

    /** 두 공항을 한 단위 시간 진행. 먼저 끝난 공항은 멈춰 있고, 둘 다 끝나면 아무것도 안 한다 */
    public void step() {
        leftStepped = rightStepped = false;
        if (finished()) return;
        now++;
        if (!done(left))  { left.step();  leftStepped = true; }
        if (!done(right)) { right.step(); rightStepped = true; }
        leftHistory.record(now, left.waitingLandings(), left.waitingTakeoffs());
        rightHistory.record(now, right.waitingLandings(), right.waitingTakeoffs());
    }

    public boolean finished() { return done(left) && done(right); }
    public int now()          { return now; }
    public int steps()        { return plan.lastTime(); }
    public AirPort left()     { return left; }
    public AirPort right()    { return right; }
    public QueueHistory leftHistory()  { return leftHistory; }
    public QueueHistory rightHistory() { return rightHistory; }

    /** 마지막 step()에서 그 공항에 일어난 사건 (진행하지 않았으면 빈 목록) */
    public List<String> log(boolean rightSide) {
        if (rightSide) return rightStepped ? right.getLog() : List.of();
        return leftStepped ? left.getLog() : List.of();
    }

    /** 끝났을 때 결과 (키: 알고리즘 이름, Baseline → LRU 순) */
    public Map<String, Statistics> results() {
        if (!finished()) throw new IllegalStateException("아직 진행 중");
        Map<String, Statistics> m = new LinkedHashMap<>();
        m.put(left.policyName(), left.getStats());
        m.put(right.policyName(), right.getStats());
        return m;
    }
}
