package pixeltower.game;

import java.util.*;

/**
 * 활주로 사건: 화재(소방차로 진화), 조류 잔해(클릭으로 청소), 측풍(시간이 지나면). 폐쇄 중에는 아무도 쓰지 못한다.
 * Shift가 매 step 뒤 tick()을 부르고, 그 다음 이번 step의 착륙으로 생긴 사건을 건다
 * (그래서 폐쇄는 사건이 일어난 다음 틱부터 적용되고, 새 사건은 처음 길이를 온전히 가진다).
 */
public final class Incidents {
    public enum Kind { NONE, FIRE, DEBRIS, CROSSWIND }

    private final Loadout l;
    private final Kind[] kind;
    private final int[] remaining;
    private final boolean[] truck;
    private final List<List<Float>> debris = new ArrayList<>();

    public Incidents(int runways, Loadout l) {
        this.l = l;
        kind = new Kind[runways];
        Arrays.fill(kind, Kind.NONE);
        remaining = new int[runways];
        truck = new boolean[runways];
        for (int i = 0; i < runways; i++) debris.add(new ArrayList<>());
    }

    public boolean closed(int r)          { return kind[r] != Kind.NONE; }
    public Kind kind(int r)               { return kind[r]; }
    public int remaining(int r)           { return remaining[r]; }
    public boolean truckDispatched(int r) { return truck[r]; }
    /** 남은 잔해의 x 좌표 (읽기 전용) */
    public List<Float> debrisX(int r)     { return Collections.unmodifiableList(debris.get(r)); }

    public void fire(int r)               { open(r); kind[r] = Kind.FIRE; remaining[r] = l.fireClose; }

    public void debris(int r, Random rand) {
        open(r);
        kind[r] = Kind.DEBRIS;
        remaining[r] = l.debrisAutoClear;
        for (int i = 0; i < 3; i++) debris.get(r).add(30f + rand.nextInt(261));
    }

    /** 측풍: 이미 닫힌 활주로는 그대로 둔다 */
    public void crosswind(int r, int ticks) {
        if (closed(r)) return;
        kind[r] = Kind.CROSSWIND;
        remaining[r] = ticks;
    }

    /** 불난 활주로에 소방차 출동: 남은 폐쇄 시간을 truckTicks로 줄인다 (한 번만) */
    public boolean dispatchTruck(int r) {
        if (kind[r] != Kind.FIRE || truck[r]) return false;
        truck[r] = true;
        remaining[r] = Math.min(remaining[r], l.truckTicks);
        return true;
    }

    /** 잔해 하나 치우기. 다 치우면 활주로가 열린다 */
    public boolean clickDebris(int r, int index) {
        List<Float> d = debris.get(r);
        if (kind[r] != Kind.DEBRIS || index < 0 || index >= d.size()) return false;
        d.remove(index);
        if (d.isEmpty()) open(r);
        return true;
    }

    public void tick() {
        for (int r = 0; r < kind.length; r++)
            if (kind[r] != Kind.NONE && --remaining[r] <= 0) open(r);
    }

    private void open(int r) {
        kind[r] = Kind.NONE;
        remaining[r] = 0;
        truck[r] = false;
        debris.get(r).clear();
    }
}
