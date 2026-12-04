package pixeltower.game;

/** 비행기 id → "KE402" 같은 콜사인 (결정적) */
public final class Callsigns {
    private static final String[] AIRLINES = {"KE", "OZ", "LJ", "TW", "7C", "ZE", "BX", "RS"};

    private Callsigns() {}

    public static String of(int planeId) {
        int h = Mix.of(planeId, 0xC5);
        return AIRLINES[h % AIRLINES.length] + (100 + (h / AIRLINES.length) % 900);
    }
}
