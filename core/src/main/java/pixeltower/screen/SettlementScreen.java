package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.*;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.Pointer;

/** 결산: 항목이 슬롯머신처럼 차례로 올라가고(클릭 = 건너뛰기) 합계·SP·등급 도장 "쾅" */
public class SettlementScreen extends BaseScreen {
    private static final float STEP = 0.4f, COUNT = 0.35f;
    private static final Color TEXT = new Color(0.85f, 0.9f, 1f, 1f), DIM = new Color(0.6f, 0.65f, 0.75f, 1f);
    private final Career career;
    private final Shift shift;
    private final Settlement st;
    private final int shiftNo;
    private final NineButton next = new NineButton("업그레이드", Style.GREEN, 200, 10, 90, 16);
    private float t;

    public SettlementScreen(PixelTowerGame game, Career career, Shift shift) {
        super(game);
        this.career = career;
        this.shift = shift;
        this.st = Settlement.of(shift, career);
        this.shiftNo = career.shiftNo;
        career.finishShift(st, shift);
        CareerBackdrop.save(game, career);
        if (game.options().screenshot()) t = 10;
    }

    public static SettlementScreen demo(PixelTowerGame game) {
        Career c = new Career(1);
        Shift s = new Shift(GameRules.base(), c.loadout(), c.seedForShift());
        DemoBot.run(s, s.rules().shiftTicks());
        return new SettlementScreen(game, c, s);
    }

    private float stampAt() { return STEP * st.lines().size() + 0.6f; }

    @Override
    protected void update(float delta, Pointer p) {
        float before = t;
        t += delta;
        boolean skip = p.justPressed() && t < stampAt();
        for (int i = 0; i < p.keys().size; i++) {
            int k = p.keys().get(i);
            if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) { if (t < stampAt()) skip = true; else { open(); return; } }
        }
        if (skip) { t = stampAt(); return; }
        if (before < stampAt() && t >= stampAt()) game.sfx().play("stamp");
        else for (int i = 0; i < st.lines().size(); i++) if (before < STEP * i && t >= STEP * i) game.sfx().play("click");
        if (t >= stampAt() && next.update(p)) open();
    }

    private void open() { game.go(new UpgradeScreen(game, career)); }

    @Override
    protected void draw(SpriteBatch batch) {
        CareerBackdrop.draw(game, batch, career.tier, shift.loadout().night, 0.68f);
        BitmapFont font = game.fonts().ui();
        font.draw(batch, "근무 " + shiftNo + " 결산", 0, 168, 320, Align.center, false);
        float y = 148;
        for (int i = 0; i < st.lines().size(); i++) {
            float age = t - STEP * i;
            if (age < 0) break;
            Settlement.Line l = st.lines().get(i);
            int shown = (int) (l.value() * Math.min(1, age / COUNT));
            small(batch, font, l.label(), 50, y - i * 11, 0, Align.left, TEXT);
            small(batch, font, String.format("%,d", shown), 150, y - i * 11, 70, Align.right, Color.GOLD);
        }
        float done = STEP * st.lines().size();
        if (t >= done) {
            rect(batch, 50, y - st.lines().size() * 11 + 3, 170, 1, DIM);
            float ty = y - st.lines().size() * 11 - 2;
            small(batch, font, "합계", 50, ty, 0, Align.left, Color.WHITE);
            small(batch, font, String.format("%,d", st.total()), 150, ty, 70, Align.right, Color.WHITE);
            String mul = career.loadout().spMul > 1 ? String.format(" (×%.1f)", career.loadout().spMul) : "";
            small(batch, font, "획득 SP" + mul, 50, ty - 12, 0, Align.left, new Color(0.5f, 1f, 0.6f, 1f));
            small(batch, font, "+" + String.format("%,d", st.sp()), 150, ty - 12, 70, Align.right, new Color(0.5f, 1f, 0.6f, 1f));
        }
        if (t >= stampAt()) {
            float a = t - stampAt();
            float s = a < 0.15f ? 3 - 2 * (a / 0.15f) : 1;
            float shake = a < 0.3f ? (float) Math.sin(a * 90) * 2 * (1 - a / 0.3f) : 0;
            Texture g = game.art().tex("ui/grade_" + st.grade() + ".png");
            float w = g.getWidth() * s, h = g.getHeight() * s;
            batch.draw(g, 262 - w / 2 + shake, 100 - h / 2, w, h);
            small(batch, font, "평가", 232, 132, 60, Align.center, DIM);
            small(batch, font, "보유 SP " + career.sp, 20, 24, 0, Align.left, Color.GOLD);
            int left = career.sortiesToNextTier();
            small(batch, font, career.tier >= Tiers.MAX ? "최고 등급" : "다음 등급까지 처리 " + left + "대", 20, 15, 0, Align.left, DIM);
            next.draw(batch, game.art(), font);
        } else {
            small(batch, font, "클릭해서 건너뛰기", 0, 18, 320, Align.center, DIM);
        }
    }
}
