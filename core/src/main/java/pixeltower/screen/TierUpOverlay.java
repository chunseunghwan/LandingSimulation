package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.render.Pointer;
import pixeltower.tower.Balance;
import pixeltower.tower.EmergencyKind;
import pixeltower.tower.Skills;

import java.util.ArrayList;
import java.util.List;

/** 승급 컷신 (요청서 v2 §5): 터미널이 커지고 활주로가 깔린다. 새로 열린 것 목록. 클릭하면 닫힌다 */
final class TierUpOverlay implements TowerScreen.Overlay {
    private static final String[] BADGES = {"tier_2_general", "tier_3_domestic", "tier_4_intl", "tier_5_hub", "tier_6_megahub"};
    private final TowerScreen s;
    private final int tier;
    private final List<String> lines;
    private float t;

    static String badge(int tier) { return "icons/" + BADGES[Math.max(0, Math.min(4, tier))] + ".png"; }

    TierUpOverlay(TowerScreen s, int tier) {
        this.s = s;
        this.tier = tier;
        this.lines = unlocks(s.b, tier);
        s.game().sfx().play("fanfare");
    }

    static List<String> unlocks(Balance b, int tier) {
        List<String> out = new ArrayList<>();
        out.add("활주로 상한 " + b.tierRunways[tier] + "개");
        out.add("평판 ×" + fmt(b.tierRepMul[tier]) + " · 골드 ×" + fmt(b.tierGoldMul[tier]));
        for (EmergencyKind k : EmergencyKind.values()) if (k.unlockTier() == tier) out.add("긴급: " + k.nameKo());
        for (Skills.Skill k : Skills.ALL) if (k.unlockTier() == tier) out.add("능력치: " + k.nameKo());
        if (tier == b.nightFromTier) out.add("야간 (짝수 날)");
        if (tier == b.tiers() - 1) out.add("최고 등급 달성!");
        return out;
    }

    private static String fmt(double v) { return v == Math.floor(v) ? Integer.toString((int) v) : Double.toString(v); }

    @Override
    public boolean update(float delta, Pointer p) {
        t += delta;
        return t > 1.2f && (p.justPressed() || t > 6f);
    }

    @Override
    public void draw(SpriteBatch batch) {
        float wipe = Math.min(1, t * 2.5f);
        s.rectPublic(batch, 0, 0, 320 * wipe, 180, new Color(0.05f, 0.06f, 0.14f, 0.93f));
        if (t < 0.4f) return;
        BitmapFont font = s.font();
        Texture title = s.game().art().tex("ui/text_tierup.png");
        float bounce = (float) Math.max(0, Math.sin(Math.min(1, (t - 0.4f) * 3) * Math.PI) * 6);
        batch.draw(title, (320 - title.getWidth()) / 2f, 138 + bounce);
        batch.draw(s.game().art().tex(badge(tier)), 148, 108);
        font.setColor(TowerScreen.GOLD);
        font.draw(batch, s.b.tierNames[tier], 0, 102, 320, Align.center, false);
        font.setColor(Color.WHITE);
        // 활주로가 깔리는 연출
        float lay = Math.max(0, Math.min(1, (t - 0.6f) * 1.2f));
        s.rectPublic(batch, 60, 80, 200 * lay, 6, new Color(0.3f, 0.31f, 0.35f, 1));
        for (float x = 66; x < 60 + 200 * lay - 6; x += 12) s.rectPublic(batch, x, 82, 6, 2, Color.WHITE);
        float ly = 74;
        for (int i = 0; i < lines.size(); i++) {
            if (t < 1.0f + i * 0.25f) break;
            s.smallPublic(batch, "+ " + lines.get(i), 0, ly, 320, Align.center, i < 2 ? TowerScreen.TEXT : TowerScreen.GOOD);
            ly -= 8;
        }
        if (t > 1.2f) s.smallPublic(batch, "클릭해서 계속", 0, 12, 320, Align.center, TowerScreen.DIM);
    }
}
