package pixeltower.game;

/**
 * 업그레이드 한 종류 (설계 §5.3). 효과는 effectKey로 Upgrades.apply가 Loadout에 반영한다.
 * @param perLevel  레벨당 효과 크기 (단위는 effectKey마다 다름)
 * @param baseCost  레벨 0→1 비용 (SP). 다음 레벨은 ×1.5
 */
public record Upgrade(int id, Category category, String nameKo, String descKo, String effectKey,
                      double perLevel, int baseCost, int maxLevel, int unlockTier, String icon) {

    public enum Category {
        TRAFFIC("교통·수익"), INFRA("인프라"), SAFETY("안전"), CONTROLLER("관제사"), AUTOMATION("자동화");

        private final String nameKo;
        Category(String nameKo) { this.nameKo = nameKo; }
        public String nameKo() { return nameKo; }
    }

    /** 현재 레벨 level에서 다음 레벨로 올리는 비용 */
    public int cost(int level) { return (int) Math.round(baseCost * Math.pow(1.5, level)); }
}
