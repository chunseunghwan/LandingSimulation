package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.*;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.Pointer;

import java.util.*;

/** 업그레이드: 카테고리 탭 5개, 항목 카드 2열 × 4행. 카드를 클릭하면 구매 (반짝임). 공항 확장 → 승급 컷신 */
public class UpgradeScreen extends BaseScreen {
    private static final float CARD_W = 154, CARD_H = 26, TAB_Y = 149, TAB_H = 12;
    private static final Color TEXT = new Color(0.85f, 0.9f, 1f, 1f), DIM = new Color(0.55f, 0.6f, 0.7f, 1f);
    private static final Color CARD = new Color(0.10f, 0.12f, 0.18f, 0.92f), CARD_OK = new Color(0.10f, 0.22f, 0.14f, 0.95f);
    private static final Color CARD_LOCK = new Color(0.07f, 0.07f, 0.09f, 0.9f), EDGE_OK = new Color(0.35f, 0.9f, 0.45f, 1f);
    private final Career career;
    private final NineButton start = new NineButton("근무 시작", Style.GREEN, 214, 5, 100, 16);
    private final NineButton menu = new NineButton("메뉴", Style.BLUE, 6, 5, 50, 16);
    private final Map<Integer, Float> flash = new HashMap<>();
    private Upgrade.Category tab = Upgrade.Category.TRAFFIC;
    private String message = "";
    private float time, messageAge = 9;
    private volatile double[] preview;

    public UpgradeScreen(PixelTowerGame game, Career career) {
        super(game);
        this.career = career;
        new Thread(() -> preview = AlgorithmPreview.emergencies(career.tier), "algo-preview").start();
    }

    public static UpgradeScreen demo(PixelTowerGame game) {
        Career c = new Career(1);
        c.tier = 2; c.sp = 640; c.totalSorties = 900;
        c.levels.put(1, 2); c.levels.put(3, 4); c.levels.put(8, 1);
        UpgradeScreen s = new UpgradeScreen(game, c);
        s.flash.put(3, 0.1f);
        return s;
    }

    @Override public boolean readyForScreenshot() { return preview != null; }

    private List<Upgrade> items() {
        List<Upgrade> out = new ArrayList<>();
        for (Upgrade u : Upgrades.ALL) if (u.category() == tab) out.add(u);
        return out;
    }

    private float[] cardRect(int i) {
        return new float[]{4 + (i % 2) * (CARD_W + 4), 118 - (i / 2) * (CARD_H + 3), CARD_W, CARD_H};
    }

    @Override
    protected void update(float delta, Pointer p) {
        time += delta;
        messageAge += delta;
        flash.replaceAll((k, v) -> v + delta);
        for (int i = 0; i < p.keys().size; i++) {
            int k = p.keys().get(i);
            if (k == Input.Keys.ESCAPE) { game.go(new MainMenuScreen(game)); return; }
            if (k == Input.Keys.ENTER) { game.go(new BriefingScreen(game, career)); return; }
            if (k == Input.Keys.LEFT || k == Input.Keys.RIGHT) {
                int n = Upgrade.Category.values().length, d = k == Input.Keys.LEFT ? -1 : 1;
                tab = Upgrade.Category.values()[(tab.ordinal() + d + n) % n];
            }
        }
        if (start.update(p)) { game.go(new BriefingScreen(game, career)); return; }
        if (menu.update(p)) { game.go(new MainMenuScreen(game)); return; }
        if (!p.justPressed()) return;
        for (Upgrade.Category c : Upgrade.Category.values()) {
            float x = 4 + c.ordinal() * 63;
            if (p.x() >= x && p.x() < x + 61 && p.y() >= TAB_Y && p.y() < TAB_Y + TAB_H) { tab = c; game.sfx().play("click"); return; }
        }
        List<Upgrade> items = items();
        for (int i = 0; i < items.size(); i++) {
            float[] r = cardRect(i);
            if (p.x() < r[0] || p.x() >= r[0] + r[2] || p.y() < r[1] || p.y() >= r[1] + r[3]) continue;
            buy(items.get(i));
            return;
        }
    }

    private void buy(Upgrade u) {
        int oldTier = career.tier;
        if (!career.buy(u)) {
            message = reason(u);
            messageAge = 0;
            game.sfx().play("buzz");
            return;
        }
        CareerBackdrop.save(game, career);
        flash.put(u.id(), 0f);
        game.sfx().play("buy");
        if (u.id() == Upgrades.EXPAND) game.go(new TierUpScreen(game, career, oldTier));
    }

    private String reason(Upgrade u) {
        if (u.unlockTier() > career.tier) return Tiers.nameKo(u.unlockTier()) + "부터 살 수 있다";
        if (u.id() == Upgrades.EXPAND) {
            if (career.tier >= Tiers.MAX) return "이미 최고 등급";
            if (career.sortiesToNextTier() > 0) return "처리 " + career.sortiesToNextTier() + "대 더 필요";
        } else if (career.level(u.id()) >= u.maxLevel()) return "최대 레벨";
        return "SP가 부족하다 (" + career.cost(u) + " 필요)";
    }

    @Override
    protected void draw(SpriteBatch batch) {
        CareerBackdrop.draw(game, batch, career, 0.72f);
        BitmapFont font = game.fonts().ui();
        rect(batch, 0, 164, 320, 16, new Color(0.05f, 0.06f, 0.1f, 0.9f));
        game.art();
        batch.draw(game.art().tex("effects/coin_0.png"), 6, 168);
        small(batch, font, "SP " + String.format("%,d", career.sp), 16, 176, 0, Align.left, Color.GOLD);
        small(batch, font, "업그레이드 · " + Tiers.nameKo(career.tier), 0, 176, 320, Align.center, Color.WHITE);
        String next = career.tier >= Tiers.MAX ? "최고 등급" : "다음 등급까지 처리 " + career.sortiesToNextTier() + "대";
        small(batch, font, next, 200, 176, 114, Align.right, career.sortiesToNextTier() == 0 && career.tier < Tiers.MAX ? Color.GREEN : TEXT);

        for (Upgrade.Category c : Upgrade.Category.values()) {
            float x = 4 + c.ordinal() * 63;
            boolean sel = c == tab;
            boolean any = false;
            for (Upgrade u : Upgrades.ALL) any |= u.category() == c && career.canBuy(u);
            rect(batch, x, TAB_Y, 61, TAB_H, sel ? new Color(0.25f, 0.4f, 0.7f, 1f) : new Color(0.12f, 0.14f, 0.2f, 0.95f));
            small(batch, font, c.nameKo(), x, TAB_Y + 10, 61, Align.center, sel ? Color.WHITE : DIM);
            if (any) rect(batch, x + 56, TAB_Y + 8, 3, 3, EDGE_OK);
        }

        List<Upgrade> items = items();
        for (int i = 0; i < items.size(); i++) drawCard(batch, font, items.get(i), cardRect(i));

        start.draw(batch, game.art(), font);
        menu.draw(batch, game.art(), font);
        if (messageAge < 1.6f) small(batch, font, message, 60, 16, 150, Align.center, Color.SALMON);
        else small(batch, font, "카드를 클릭하면 구매 · ←→ 탭", 60, 16, 150, Align.center, DIM);
    }

    private void drawCard(SpriteBatch batch, BitmapFont font, Upgrade u, float[] r) {
        boolean locked = u.unlockTier() > career.tier;
        boolean can = career.canBuy(u);
        int lv = career.level(u.id());
        boolean maxed = u.id() != Upgrades.EXPAND && lv >= u.maxLevel() || u.id() == Upgrades.EXPAND && career.tier >= Tiers.MAX;
        rect(batch, r[0], r[1], r[2], r[3], locked ? CARD_LOCK : can ? CARD_OK : CARD);
        if (can) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 4);
            Color e = new Color(EDGE_OK.r, EDGE_OK.g, EDGE_OK.b, 0.5f + 0.5f * pulse);
            rect(batch, r[0], r[1], r[2], 1, e); rect(batch, r[0], r[1] + r[3] - 1, r[2], 1, e);
            rect(batch, r[0], r[1], 1, r[3], e); rect(batch, r[0] + r[2] - 1, r[1], 1, r[3], e);
        }
        Color old = batch.getColor().cpy();
        if (locked) batch.setColor(0.35f, 0.35f, 0.4f, 1f);
        batch.draw(game.art().tex(u.icon()), r[0] + 4, r[1] + 5);
        batch.setColor(old);
        small(batch, font, u.nameKo(), r[0] + 24, r[1] + 24, 0, Align.left, locked ? DIM : Color.WHITE);
        String lvText = u.id() == Upgrades.EXPAND ? "등급 " + career.tier + "/" + Tiers.MAX : "Lv " + lv + "/" + u.maxLevel();
        small(batch, font, lvText, r[0], r[1] + 24, r[2] - 4, Align.right, maxed ? Color.GOLD : TEXT);
        String desc = u.descKo();
        if (u.id() == 28 && preview != null)
            desc = String.format("긴급 평균  B %.1f · LRU %.1f · 연료 %.1f", preview[0], preview[1], preview[2]);
        small(batch, font, desc, r[0] + 24, r[1] + 16, r[2] - 26, Align.left, locked ? DIM : TEXT);
        String cost;
        Color cc;
        if (locked) { cost = Tiers.nameKo(u.unlockTier()) + "부터"; cc = DIM; }
        else if (maxed) { cost = "MAX"; cc = Color.GOLD; }
        else if (u.id() == Upgrades.EXPAND && career.sortiesToNextTier() > 0) { cost = career.cost(u) + " SP · 처리 " + career.sortiesToNextTier() + "대 더"; cc = Color.SALMON; }
        else { cost = career.cost(u) + " SP"; cc = can ? Color.GOLD : Color.SALMON; }
        small(batch, font, cost, r[0] + 24, r[1] + 8, 0, Align.left, cc);
        Float f = flash.get(u.id());
        if (f != null && f < 0.6f) {                  // 구매 반짝임
            float a = 1 - f / 0.6f;
            rect(batch, r[0], r[1], r[2], r[3], new Color(1f, 1f, 0.8f, 0.6f * a));
            for (int k = 0; k < 6; k++) {
                float ang = k * 1.047f + f * 3, d = 6 + f * 40;
                rect(batch, r[0] + 12 + (float) Math.cos(ang) * d, r[1] + 13 + (float) Math.sin(ang) * d * 0.6f, 2, 2, new Color(1f, 0.85f, 0.2f, a));
            }
        }
    }
}
