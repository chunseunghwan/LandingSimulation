package pixeltower.model;

import java.util.List;

/** 공항의 활주로 구성 (게임에서 활주로를 늘릴 수 있도록 설정으로 분리) */
public record AirportConfig(List<RunwaySpec> runways) {
    public AirportConfig {
        if (runways.isEmpty()) throw new IllegalArgumentException("활주로가 하나 이상 필요");
        runways = List.copyOf(runways);
    }

    /** 과제 구성: R1·R2 이착륙(착륙 큐 2, 이륙 큐 1), R3 이륙 전용(이륙 큐 1) */
    public static AirportConfig assignment() {
        return new AirportConfig(List.of(
                new RunwaySpec(true, 2, true),
                new RunwaySpec(true, 2, true),
                new RunwaySpec(false, 0, true)));
    }
}
