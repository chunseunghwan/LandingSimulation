package pixeltower.tower;

/**
 * 연료 부족이 아닌 긴급 유형 (기존 명세 §3.3). countdown = 선언 때 남는 시간(초, 연료보다 짧으면 이 값),
 * unlockTier = 이 등급(0부터)부터 등장, weight = 고를 비중.
 */
public enum EmergencyKind {
    ENGINE_FIRE("엔진 화재", "Mayday, engine fire!", 18, 1, 3),
    MEDICAL("응급 환자", "Pan-pan, medical emergency!", 25, 1, 3),
    BIRD_STRIKE("조류 충돌", "Mayday, bird strike!", 20, 1, 3),
    MECHANICAL("기체 결함", "Mayday, hydraulic failure!", 30, 2, 2);

    private final String nameKo, radio;
    private final int countdown, unlockTier, weight;

    EmergencyKind(String nameKo, String radio, int countdown, int unlockTier, int weight) {
        this.nameKo = nameKo; this.radio = radio; this.countdown = countdown;
        this.unlockTier = unlockTier; this.weight = weight;
    }

    public String nameKo()  { return nameKo; }
    public String radio()   { return radio; }
    public int countdown()  { return countdown; }
    public int unlockTier() { return unlockTier; }
    public int weight()     { return weight; }
}
