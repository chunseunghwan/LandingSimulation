package pixeltower.game;

/**
 * 긴급 유형 6종 (설계 §4.4). countdown = 카드 카운트다운 시작값 (연료 부족은 0 = 비행기의 남은 제한 시간 그대로).
 * weight = 무작위 선언 때 고를 비중, unlockTier = 이 등급부터 등장.
 */
public enum EmergencyType {
    FUEL("연료 부족", "Mayday, minimum fuel!", 0, 1, 0),
    ENGINE_FIRE("엔진 화재", "Mayday, engine fire!", 5, 1, 3),
    MEDICAL("응급 환자", "Pan-pan, medical emergency on board!", 10, 2, 3),
    BIRD_STRIKE("조류 충돌", "Mayday, bird strike, engine damage!", 6, 3, 3),
    MECHANICAL("기체 결함", "Mayday, hydraulic failure, need longest runway!", 12, 4, 2),
    HIJACK("하이재킹 경보", "Squawk 7500, unlawful interference!", 6, 5, 1);

    private final String nameKo, radio;
    private final int countdown, unlockTier, weight;

    EmergencyType(String nameKo, String radio, int countdown, int unlockTier, int weight) {
        this.nameKo = nameKo;
        this.radio = radio;
        this.countdown = countdown;
        this.unlockTier = unlockTier;
        this.weight = weight;
    }

    public String nameKo()  { return nameKo; }
    /** 무전 대사 (영문) */
    public String radio()   { return radio; }
    public int countdown()  { return countdown; }
    public int unlockTier() { return unlockTier; }
    public int weight()     { return weight; }
}
