package pixeltower.game;

import pixeltower.model.*;

import java.util.*;

/**
 * 콘솔 스트립 보드에 보일 것: 각 큐의 선두만 (큐 재정렬 금지 — 선두를 꺼내는 건 원래 처리 방식과 같다).
 * 착륙 = 남은 제한 시간 오름차순, 이륙 = 기다린 시간 내림차순, 같으면 id 순. 열마다 stripsPerColumn장까지.
 */
public record StripBoard(List<Strip> landing, List<Strip> takeoff, int moreLanding, int moreTakeoff) {

    public static StripBoard of(AirPort a, PlayerEmergencyHandler h, int now, Loadout l, int declareAt) {
        List<Strip> land = new ArrayList<>(), off = new ArrayList<>();
        for (Runway r : a.runways()) {
            for (ArrayDeque<AirPlane> q : r.landingQueues()) {
                AirPlane p = q.peek();
                if (p != null) land.add(new Strip(p, true, now - p.arrivalTime(), h.stripReservation(p.id()),
                        p.limitTime() <= declareAt + l.warnRange));
            }
            AirPlane t = r.takeoffQueue().peek();
            if (t != null) off.add(new Strip(t, false, now - t.arrivalTime(), h.stripReservation(t.id()), false));
        }
        land.sort(Comparator.comparingInt((Strip s) -> s.plane().limitTime()).thenComparingInt(s -> s.plane().id()));
        off.sort(Comparator.comparingInt((Strip s) -> -s.waited()).thenComparingInt(s -> s.plane().id()));
        int n = l.stripsPerColumn;
        List<Strip> landShown = List.copyOf(land.subList(0, Math.min(n, land.size())));
        List<Strip> offShown = List.copyOf(off.subList(0, Math.min(n, off.size())));
        return new StripBoard(landShown, offShown, a.waitingLandings() - landShown.size(), a.waitingTakeoffs() - offShown.size());
    }
}
