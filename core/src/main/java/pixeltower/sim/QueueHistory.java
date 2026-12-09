package pixeltower.sim;

import java.util.ArrayList;
import java.util.List;

/** 단위 시간마다 대기 중인 착륙기·이륙기 수 기록 (큐 길이 추이 그래프용) */
public class QueueHistory {
    private final List<int[]> rows = new ArrayList<>();
    private int max;

    public void record(int t, int waitingLandings, int waitingTakeoffs) {
        rows.add(new int[]{t, waitingLandings, waitingTakeoffs});
        max = Math.max(max, waitingLandings + waitingTakeoffs);
    }

    public int size()           { return rows.size(); }
    public int timeAt(int i)    { return rows.get(i)[0]; }
    public int landingAt(int i) { return rows.get(i)[1]; }
    public int takeoffAt(int i) { return rows.get(i)[2]; }
    public int totalAt(int i)   { return landingAt(i) + takeoffAt(i); }
    /** 지금까지 가장 큰 (착륙 + 이륙) 대기 수 */
    public int max()            { return max; }
}
