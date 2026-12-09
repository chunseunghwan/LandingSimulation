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

/** 승급 컷신 (요청서 v2 §5): 터미널이 커지고 활주로가 깔린다. 새로 열린 것 목록 (길면 드래그·휠로 스크롤). 클릭하면 닫힌다 */
final class TierUpOverlay implements TowerScreen.Overlay {
    private static final String[] BADGES = {"tier_2_general", "tier_3_domestic", "tier_4_intl", "tier_5_hub", "tier_6_megahub", "tier_7_space"};
    /** 목록 영역 (위 끝·아래 끝 y)과 줄 간격 */
    static final float LIST_TOP = 74, LIST_BOTTOM = 22, ROW = 8;
    private final TowerScreen s;
    private final int tier;
    private final List<String> lines;
    private float t, scroll, pressY, scrollAtPress;
    private boolean dragged;

    static String badge(int tier) { return "icons/" + BADGES[Math.max(0, Math.min(BADGES.length - 1, tier))] + ".png"; }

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

    /** 목록이 영역보다 길면 스크롤할 수 있는 거리 */
    float maxScroll() { return Math.max(0, lines.size() * ROW - (LIST_TOP - LIST_BOTTOM)); }

    @Override
    public boolean update(float delta, Pointer p) {
        t += delta;
        if (p.scroll() != 0) scroll += p.scroll() * ROW;
        if (p.justPressed()) { pressY = p.y(); scrollAtPress = scroll; dragged = false; }
        if (p.down()) {
            float dy = p.y() - pressY;                    // 위로 끌면 아래 줄이 올라온다
            if (Math.abs(dy) > 3) dragged = true;
            if (dragged) scroll = scrollAtPress + dy;
        }
        scroll = Math.max(0, Math.min(maxScroll(), scroll));
        if (t <= 1.2f) return false;
        if (p.justReleased() && !dragged) return true;
        return maxScroll() == 0 && t > 6f;               // 다 보이면 잠시 뒤 저절로 닫힌다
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
        for (int i = 0; i < lines.size(); i++) {
            if (t < 1.0f + Math.min(i, 6) * 0.25f) break;
            float ly = LIST_TOP - i * ROW + scroll;
            if (ly > LIST_TOP + 0.5f || ly - ROW < LIST_BOTTOM - 0.5f) continue;   // 영역 밖은 그리지 않는다
            s.smallPublic(batch, "+ " + lines.get(i), 0, ly, 320, Align.center, i < 2 ? TowerScreen.TEXT : TowerScreen.GOOD);
        }
        float max = maxScroll();
        if (max > 0) {                                   // 스크롤 막대
            float h = LIST_TOP - LIST_BOTTOM, thumb = Math.max(8, h * h / (h + max));
            s.rectPublic(batch, 262, LIST_BOTTOM, 2, h, new Color(1, 1, 1, 0.15f));
            s.rectPublic(batch, 262, LIST_TOP - thumb - (h - thumb) * scroll / max, 2, thumb, TowerScreen.GOLD);
        }
        if (t > 1.2f) s.smallPublic(batch, "클릭해서 계속", 0, 12, 320, Align.center, TowerScreen.DIM);
    }
}
