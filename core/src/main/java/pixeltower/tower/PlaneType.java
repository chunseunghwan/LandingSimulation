package pixeltower.tower;

/** 기종: 위에서 본 스프라이트와 크기 */
public enum PlaneType {
    SMALL("소형", "top/plane_small", 7),
    MEDIUM("중형", "top/plane_medium", 8),
    LARGE("대형", "top/plane_large", 10),
    CARGO("화물", "top/plane_cargo", 10);

    private final String nameKo, base;
    private final int radius;

    PlaneType(String nameKo, String base, int radius) {
        this.nameKo = nameKo;
        this.base = base;
        this.radius = radius;
    }

    public String nameKo()          { return nameKo; }
    public String sprite()          { return base + ".png"; }
    public String emergencySprite() { return base + "_emergency.png"; }
    /** 클릭 판정 반지름 (월드 px) */
    public int radius()             { return radius; }

    public int gold(Balance b) {
        return switch (this) {
            case SMALL -> b.goldSmall;
            case MEDIUM -> b.goldMedium;
            case LARGE -> b.goldLarge;
            case CARGO -> b.goldCargo;
        };
    }
}
