package pixeltower.sim;

import pixeltower.model.*;
import pixeltower.policy.*;

import java.util.Random;

/**
 * 과제 제출용 콘솔 실행기 (GUI는 ui.GameLauncher → "과제 시뮬레이션").
 * 과제 조건 그대로: 시간당 착륙기·이륙기 0~3대 도착, 도착은 실행마다 랜덤, 10단위 시간마다 주기 출력.
 *
 * 사용법: java Simulate [알고리즘=baseline|lru|compare] [시뮬레이션 시간=100]
 * 예)     java Simulate lru 200
 *         java Simulate compare 1000
 * 파일로 저장: java Simulate baseline 100 > result.txt
 */
public class Simulate {
    static final int MAX_PER_STEP = 3, PRINT_INTERVAL = 10;

    public static void main(String[] args) {
        String algorithm = args.length > 0 ? args[0].toLowerCase() : "baseline";
        int steps = args.length > 1 ? Integer.parseInt(args[1]) : 100;
        SimulationReport.Options o = new SimulationReport.Options(new Random().nextLong(), steps, PRINT_INTERVAL, MAX_PER_STEP);

        switch (algorithm) {
            case "baseline" -> SimulationReport.run(o, new BaselinePolicy(), System.out);
            case "lru"      -> SimulationReport.run(o, new LruPolicy(), System.out);
            case "compare"  -> SimulationReport.compare(o, System.out);
            default -> System.out.println("알고리즘은 baseline, lru, compare 중 하나: " + algorithm);
        }
    }
}
