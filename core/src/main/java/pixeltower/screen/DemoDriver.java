package pixeltower.screen;

import pixeltower.tower.Plane;
import pixeltower.tower.Tower;

/** 스크린샷 검증용 상태 만들기: 간단한 봇으로 잠시 진행한 뒤 멈춘다 */
final class DemoDriver {
    private DemoDriver() {}

    /** 빈 활주로마다 기다린 비행기를 하나씩 보낸다 (긴급 먼저) */
    static void bot(Tower t) {
        for (int r = 0; r < t.runways().size(); r++) {
            if (!t.runwayFree(r)) continue;
            Plane best = null;
            for (Plane p : t.planes()) {
                if (!p.waiting() || p.state() == Plane.State.INBOUND || !t.usable(p, r)) continue;
                if (best == null || (p.emergency() && !best.emergency())) best = p;
            }
            if (best != null) t.assign(best.id(), r);
        }
    }

    static void warmUp(TowerScreen s, String name) {
        Tower t = s.tower;
        double seconds = name.equals("play-big") ? 50 : 38;
        for (int i = 0; i < seconds * 20; i++) {
            if (i % 30 == 0 && i < seconds * 20 - 80) bot(t);
            t.update(0.05);
            s.time += 0.05f;
        }
        t.drainEvents();
        t.spawnLanding(pixeltower.tower.PlaneType.MEDIUM, 40);
        t.spawnLanding(pixeltower.tower.PlaneType.LARGE, 17);
        t.spawnTakeoff(pixeltower.tower.PlaneType.SMALL);
        t.spawnTakeoff(pixeltower.tower.PlaneType.CARGO);
        for (int i = 0; i < 140; i++) { t.update(0.05); s.time += 0.05f; }
        s.events();
        if (name.equals("play-select") || name.equals("play-big")) {
            for (Plane p : t.planes())
                if (p.isLanding() && p.state() == Plane.State.HOLDING) { s.selected = p.id(); break; }
        }
    }
}
