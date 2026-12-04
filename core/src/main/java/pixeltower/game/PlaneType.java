package pixeltower.game;

/** 기종: 스프라이트와 기본 수당 */
public enum PlaneType {
    SMALL(10, "planes/plane_small"),
    MEDIUM(15, "planes/plane_medium"),
    LARGE(25, "planes/plane_large");

    private final int payout;
    private final String base;

    PlaneType(int payout, String base) {
        this.payout = payout;
        this.base = base;
    }

    public int payout()             { return payout; }
    public String sprite()          { return base + ".png"; }
    public String emergencySprite() { return base + "_emergency.png"; }

    /** id에서 결정적으로: 소형 50%, 중형 35%, 대형 15% */
    public static PlaneType of(int planeId) {
        int r = Mix.of(planeId, 0x51) % 100;
        if (r < 50) return SMALL;
        if (r < 85) return MEDIUM;
        return LARGE;
    }
}
