package pixeltower.tower;

import java.util.Random;

/** 긴급 유형·화재·잔해·이벤트 (9단계에서 채운다) */
public final class Incidents {
    private final Tower t;
    private final Balance b;
    private final Random rand;

    Incidents(Tower t, Balance b, Random rand) { this.t = t; this.b = b; this.rand = rand; }

    double rateMul()          { return 1; }
    double runwayPenalty()    { return 0; }
    void maybeFault(Plane p)  { }
    void update(double dt)    { }
    void onLanded(Plane p, Runway r) { }
    double bonus(Plane p)     { return 0; }
}
