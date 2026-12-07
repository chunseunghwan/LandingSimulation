package pixeltower.tower;

/** 비행기 id → "KE402" 같은 콜사인 (결정적) */
public final class Callsigns {
    private static final String[] AIRLINES = {"KE", "OZ", "LJ", "TW", "7C", "ZE", "BX", "RS"};

    private Callsigns() {}

    public static String of(int planeId) {
        int h = planeId * 0x9E3779B1 + 0xC5;
        h ^= h >>> 16; h *= 0x85EBCA6B; h ^= h >>> 13; h *= 0xC2B2AE35; h ^= h >>> 16;
        h &= 0x7FFFFFFF;
        return AIRLINES[h % AIRLINES.length] + (100 + (h / AIRLINES.length) % 900);
    }
}
