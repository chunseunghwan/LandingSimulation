package landing;

import java.util.*;

public class Runway {

    final int numder;
    final boolean canLand;
    final List<ArrayDeque<AirPlane>> landingQueue;
    final ArrayDeque<AirPlane> takeoffQueue;
    boolean used;

    Runway(int numder, boolean canLand) {
        this.numder = numder;
        this.canLand = canLand;
        this.landingQueue = canLand ? List.of(new ArrayDeque<>(), new ArrayDeque<>()) : List.of();
        this.takeoffQueue = new ArrayDeque<>();
    }

    void reset() { used = false; }                  // 매 시간 시작 시 호출

    // 긴급착륙: 어느 활주로든 가능
    void emergencyLand(AirPlane p) { used = true; }

    // 일반 처리: 착륙과 이륙 중 하나 선택 후 실행, 처리한 비행기 반환
    AirPlane serve() {
        // 1) 앞쪽 착륙기 limitTime이 임계값 이하면 착륙
        // 2) 아니면 착륙 큐 합과 이륙 큐 중 더 긴 쪽 처리
        // 3) 처리했으면 used = true
        return null;
    }

    int landingSize() {
        return landingQueue.stream().mapToInt(ArrayDeque::size).sum();
    }
}
