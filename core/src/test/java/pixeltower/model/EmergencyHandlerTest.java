package pixeltower.model;

import org.junit.jupiter.api.Test;
import pixeltower.policy.BaselinePolicy;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmergencyHandlerTest {

    @Test
    void autoHandlerCapsAtRunwayCount() {
        List<Runway> rw = AirportConfigTest.build(AirportConfig.assignment());
        List<AirPlane> emergencies = new ArrayList<>();
        for (int i = 0; i < 4; i++) emergencies.add(AirPlane.landing(0, 0, 1));   // 연료 0 → 제한 시간 0

        List<String> landed = new ArrayList<>();
        List<AirPlane> crashed = new ArrayList<>();
        new AutoEmergencyHandler().handle(emergencies, rw, new BaselinePolicy(), new EmergencyContext() {
            public void land(AirPlane p, Runway r) { landed.add("R" + r.number() + "#" + p.id()); }
            public void crash(AirPlane p)          { crashed.add(p); }
            public AirPlane goAround(Runway r)     { return null; }
        });

        assertEquals(3, landed.size());
        assertEquals(1, crashed.size());
        // 과제 순서: R3 → R1 → R2, 넘친 마지막 비행기가 사고
        assertEquals(List.of("R3", "R1", "R2"), landed.stream().map(s -> s.substring(0, 2)).toList());
        assertEquals(emergencies.get(3), crashed.get(0));
    }
}
