package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.Career;
import pixeltower.game.Tiers;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.PlayLayout;
import pixeltower.render.Pointer;

import java.util.List;

/** 승급 컷신: 옛 배경 → 새 배경 세로 와이프(2초), TIER UP! 튕김, 해금 목록. 메가 허브면 엔딩으로 */
public class TierUpScreen extends BaseScreen {
    private static final float WIPE = 2f;
    private final Career career;
    private final int oldTier;
    private final List<String> unlocks;
    private final NineButton next = new NineButton("계속", Style.GREEN, 250, 8, 60, 16);
    private float t;

    public TierUpScreen(PixelTowerGame game, Career career, int oldTier) {
        super(game);
        this.career = career;
        this.oldTier = oldTier;
        this.unlocks = Tiers.unlocks(career.tier);
        game.sfx().play("fanfare");
        if (game.options().screenshot()) t = 4;
    }

    public static TierUpScreen demo(PixelTowerGame game) {
        Career c = new Career(1);
        c.tier = 3; c.bestTier = 3;
        return new TierUpScreen(game, c, 2);
    }

    @Override
    protected void update(float delta, Pointer p) {
        t += delta;
        boolean go = t > WIPE + 0.4f && next.update(p);
        for (int i = 0; i < p.keys().size; i++) {
            int k = p.keys().get(i);
            if (k == Input.Keys.ENTER || k == Input.Keys.SPACE || k == Input.Keys.ESCAPE) { if (t < WIPE) t = WIPE; else go = true; }
        }
        if (go) game.go(career.tier >= Tiers.MAX ? new EndingScreen(game, career) : new UpgradeScreen(game, career));
    }

    @Override
    protected void draw(SpriteBatch batch) {
        Texture a = game.art().tex(Tiers.background(oldTier, false)), b = game.art().tex(Tiers.background(career.tier, false));
        float u = Math.min(1, t / WIPE);
        u = u * u * (3 - 2 * u);
        int split = Math.round(320 * u);
        batch.draw(a, 0, PlayLayout.WINDOW_Y);
        if (split > 0) batch.draw(new TextureRegion(b, 0, 0, split, b.getHeight()), 0, PlayLayout.WINDOW_Y);
        if (split > 0 && split < 320) rect(batch, split - 1, PlayLayout.WINDOW_Y, 2, 108, Color.WHITE);
        batch.draw(game.art().tex("ui/window_frame.png"), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/console_panel.png"), 0, 0);
        rect(batch, 0, 0, 320, 72, new Color(0, 0, 0, 0.55f));
        BitmapFont font = game.fonts().ui();
        if (t >= WIPE * 0.6f) {
            float k = t - WIPE * 0.6f;
            float bounce = k < 0.5f ? (float) Math.abs(Math.sin(k * 9)) * (0.5f - k) * 30 : 0;
            Texture txt = game.art().tex("ui/text_tierup.png");
            batch.draw(txt, (320 - txt.getWidth()) / 2f, 140 + bounce);
            rect(batch, 90, 120, 140, 14, new Color(0, 0, 0, 0.6f));
            font.setColor(Color.GOLD);
            font.draw(batch, Tiers.nameKo(oldTier) + " → " + Tiers.nameKo(career.tier), 0, 131, 320, Align.center, false);
            font.setColor(Color.WHITE);
        }
        if (t >= WIPE) {
            small(batch, font, "새로 생긴 것", 20, 68, 0, Align.left, Color.ORANGE);
            for (int i = 0; i < unlocks.size() && i < 12; i++)
                small(batch, font, "· " + unlocks.get(i), 20 + (i / 6) * 115, 58 - (i % 6) * 8, 0, Align.left, new Color(0.85f, 0.9f, 1f, 1f));
            if (t > WIPE + 0.4f) next.draw(batch, game.art(), font);
        }
    }
}
