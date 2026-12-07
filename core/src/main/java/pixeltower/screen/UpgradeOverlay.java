package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.render.NineButton;
import pixeltower.render.Pointer;
import pixeltower.tower.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 업그레이드 창 (요청서 v2 §4.3): 언제든 열 수 있고 열면 게임이 멈춘다.
 * 탭 0 = 시설(골드) 상점, 탭 1 = 능력치(SP). 닫으면 저장하고 엔진에 반영한다.
 */
final class UpgradeOverlay implements TowerScreen.Overlay {
    static final float X = 8, Y = 18, W = 304, H = 146;
    static final float CARD_W = 147, CARD_H = 22;
    private final TowerScreen s;
    private final Balance b;
    private final Career c;
    int tab;
    private int category;
    private final NineButton shopTab, skillTab, close;
    private final List<NineButton> catTabs = new ArrayList<>();
    private float flash = -9, time;
    private int flashIndex = -1;
    /** 승급을 샀다 → 닫은 뒤 승급 컷신 */
    boolean promoted;

    UpgradeOverlay(TowerScreen s, int tab) {
        this.s = s;
        this.b = s.b;
        this.c = s.career;
        this.tab = tab;
        shopTab = new NineButton("시설 (골드)", NineButton.Style.BLUE, X + 4, Y + H - 17, 70, 14);
        skillTab = new NineButton("능력치 (SP)", NineButton.Style.BLUE, X + 78, Y + H - 17, 70, 14);
        close = new NineButton("닫기", NineButton.Style.RED, X + W - 40, Y + H - 17, 36, 14);
        Skills.Category[] cats = Skills.Category.values();
        for (int i = 0; i < cats.length; i++)
            catTabs.add(new NineButton(cats[i].nameKo(), NineButton.Style.GRAY, X + 4 + i * 59, Y + H - 33, 57, 14));
    }

    /** 카드 i 왼쪽 아래 (2열) */
    private float[] card(int i, float top) {
        return new float[]{X + 4 + (i % 2) * (CARD_W + 2), top - (i / 2 + 1) * (CARD_H + 2)};
    }

    private float cardsTop() { return tab == 0 ? Y + H - 21 : Y + H - 37; }

    private List<Skills.Skill> skillsInCategory() {
        List<Skills.Skill> out = new ArrayList<>();
        for (Skills.Skill k : Skills.ALL) if (k.category() == Skills.Category.values()[category]) out.add(k);
        return out;
    }

    @Override
    public boolean update(float delta, Pointer p) {
        time += delta;
        if (p.keys().contains(Input.Keys.ESCAPE) || close.update(p) || p.rightJustPressed()) return true;
        if (shopTab.update(p)) { tab = 0; s.game().sfx().play("click"); }
        if (skillTab.update(p)) { tab = 1; s.game().sfx().play("click"); }
        if (tab == 1)
            for (int i = 0; i < catTabs.size(); i++) if (catTabs.get(i).update(p)) { category = i; s.game().sfx().play("click"); }
        if (!p.justReleased()) return false;
        float mx = p.x(), my = p.y(), top = cardsTop();
        int n = tab == 0 ? Shop.Item.values().length : skillsInCategory().size();
        for (int i = 0; i < n; i++) {
            float[] r = card(i, top);
            if (mx < r[0] || mx > r[0] + CARD_W || my < r[1] || my > r[1] + CARD_H) continue;
            boolean ok;
            if (tab == 0) {
                Shop.Item it = Shop.Item.values()[i];
                ok = Shop.buy(b, c, it);
                if (ok && it == Shop.Item.PROMOTE) { promoted = true; return true; }
            } else ok = Skills.buy(b, c, skillsInCategory().get(i));
            if (ok) { flash = time; flashIndex = i; s.game().sfx().play("buy"); s.tower.refresh(); }
            else s.game().sfx().play("buzz");
            return false;
        }
        return false;
    }

    @Override
    public void draw(SpriteBatch batch) {
        BitmapFont font = s.font();
        s.rectPublic(batch, 0, 0, 320, 180, new Color(0, 0, 0, 0.55f));
        s.rectPublic(batch, X, Y, W, H, new Color(0.07f, 0.09f, 0.16f, 0.97f));
        s.rectPublic(batch, X, Y + H - 1, W, 1, TowerScreen.GOLD);
        shopTab.style = tab == 0 ? NineButton.Style.GREEN : NineButton.Style.BLUE;
        skillTab.style = tab == 1 ? NineButton.Style.GREEN : NineButton.Style.BLUE;
        shopTab.draw(batch, s.game().art(), font);
        skillTab.draw(batch, s.game().art(), font);
        close.draw(batch, s.game().art(), font);
        s.smallPublic(batch, "골드 " + String.format("%,d", c.gold) + "   SP " + c.sp, X + 152, Y + H - 6, 104, Align.center, TowerScreen.GOLD);
        s.smallPublic(batch, "일시정지 중 · 카드를 클릭해 구매 · Esc 닫기", X, Y + 8, W, Align.center, TowerScreen.DIM);
        if (tab == 0) drawShop(batch);
        else drawSkills(batch, font);
    }

    private void drawShop(SpriteBatch batch) {
        float top = cardsTop();
        Shop.Item[] items = Shop.Item.values();
        for (int i = 0; i < items.length; i++) {
            Shop.Item it = items[i];
            float[] r = card(i, top);
            Shop.Block blk = Shop.block(b, c, it);
            boolean promote = it == Shop.Item.PROMOTE;
            drawCard(batch, r, i, blk == Shop.Block.NONE, promote);
            batch.draw(s.game().art().tex(shopIcon(it)), r[0] + 3, r[1] + 3, 16, 16);
            String name = promote ? (c.maxTier(b) ? "최고 등급" : "승급: " + b.tierNames[c.tier + 1]) : it.nameKo();
            String lv = switch (it) {
                case RUNWAY_MIXED, RUNWAY_TAKEOFF -> c.runways.size() + "/" + b.tierRunways[c.tier] + "개";
                case STAFF -> c.staff + "/" + c.openRunways(b) + "명";
                case PROMOTE -> "";
                default -> "Lv " + Shop.level(c, it);
            };
            s.smallPublic(batch, name, r[0] + 22, r[1] + CARD_H - 2, 0, Align.left, promote ? TowerScreen.GOLD : TowerScreen.TEXT);
            s.smallPublic(batch, lv, r[0] + 22, r[1] + CARD_H - 2, CARD_W - 26, Align.right, TowerScreen.DIM);
            String desc = promote && !c.maxTier(b)
                    ? "평판 " + fmt(c.rep) + "/" + fmt(b.tierRep[c.tier + 1]) + " (소모 안 함)"
                    : it == Shop.Item.STAFF ? "활주로 1개 자동 · 급여 " + Math.round(b.staffWage * b.tierGoldMul[c.tier]) + "/일" : it.descKo();
            s.smallPublic(batch, desc, r[0] + 22, r[1] + CARD_H - 9, 0, Align.left, blk == Shop.Block.REP ? TowerScreen.BAD : TowerScreen.DIM);
            String price = switch (blk) {
                case MAX -> promote ? "-" : "최대";
                case REP -> "평판 부족";
                default -> fmt(Shop.cost(b, c, it)) + " G";
            };
            Color pc = blk == Shop.Block.NONE ? TowerScreen.GOLD : blk == Shop.Block.MAX ? TowerScreen.DIM : TowerScreen.BAD;
            s.smallPublic(batch, price, r[0] + 22, r[1] + 7, CARD_W - 26, Align.right, pc);
        }
    }

    private void drawSkills(SpriteBatch batch, BitmapFont font) {
        for (int i = 0; i < catTabs.size(); i++) {
            catTabs.get(i).style = i == category ? NineButton.Style.GREEN : NineButton.Style.GRAY;
            catTabs.get(i).draw(batch, s.game().art(), font);
        }
        float top = cardsTop();
        List<Skills.Skill> list = skillsInCategory();
        for (int i = 0; i < list.size(); i++) {
            Skills.Skill k = list.get(i);
            float[] r = card(i, top);
            boolean can = Skills.canBuy(b, c, k);
            drawCard(batch, r, i, can, k.id() == Skills.MASS);
            batch.draw(s.game().art().tex(k.icon()), r[0] + 3, r[1] + 3, 16, 16);
            int lv = c.skill(k.id());
            s.smallPublic(batch, "#" + k.id() + " " + k.nameKo(), r[0] + 22, r[1] + CARD_H - 2, 0, Align.left, TowerScreen.TEXT);
            s.smallPublic(batch, lv + "/" + k.maxLevel(), r[0] + 22, r[1] + CARD_H - 2, CARD_W - 26, Align.right, TowerScreen.DIM);
            s.smallPublic(batch, k.descKo(), r[0] + 22, r[1] + CARD_H - 9, 0, Align.left, TowerScreen.DIM);
            int cost = Skills.cost(b, c, k);
            String price = cost < 0 ? "최대" : c.tier < k.unlockTier() ? b.tierNames[k.unlockTier()] + "부터" : cost + " SP";
            Color pc = can ? TowerScreen.GOOD : cost < 0 ? TowerScreen.DIM : TowerScreen.BAD;
            s.smallPublic(batch, price, r[0] + 22, r[1] + 7, CARD_W - 26, Align.right, pc);
        }
    }

    private void drawCard(SpriteBatch batch, float[] r, int i, boolean can, boolean special) {
        boolean flashing = i == flashIndex && time - flash < 0.35f;
        Color bg = flashing ? new Color(1f, 0.95f, 0.6f, 1) : can ? new Color(0.13f, 0.2f, 0.3f, 1) : new Color(0.1f, 0.11f, 0.16f, 1);
        s.rectPublic(batch, r[0], r[1], CARD_W, CARD_H, bg);
        s.rectPublic(batch, r[0], r[1], 1, CARD_H, special ? TowerScreen.GOLD : can ? TowerScreen.GOOD : new Color(0.25f, 0.27f, 0.35f, 1));
    }

    private String shopIcon(Shop.Item it) {
        return switch (it) {
            case RUNWAY_MIXED, RUNWAY_TAKEOFF -> "icons/upgrade_runway.png";
            case TERMINAL -> "icons/upgrade_expand.png";
            case DUTY_FREE -> "top/dutyfree.png";
            case STAFF -> "top/staff.png";
            case SORTIE -> "icons/upgrade_traffic.png";
            case PROMOTE -> TierUpOverlay.badge(Math.min(c.tier + 1, 4));
        };
    }

    static String fmt(int v) { return String.format("%,d", v); }
}
