package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.Shift;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.PixelViewport;
import pixeltower.render.PlayLayout;
import pixeltower.render.Pointer;

/** 근무가 끝난 뒤의 화면 공통: 어두운 유리창 배경, 이번 근무 기록, 버튼 두 개 (새 근무 / 메인 메뉴) */
abstract class ShiftSummaryScreen extends BaseScreen {
    private static final Color DIM = new Color(0, 0, 0, 0.62f);
    private static final Color TEXT = new Color(0.85f, 0.9f, 1f, 1f);
    protected final Shift shift;
    private final NineButton again, menu;

    protected ShiftSummaryScreen(PixelTowerGame game, Shift shift, String againLabel) {
        super(game);
        this.shift = shift;
        again = new NineButton(againLabel, Style.GREEN, 96, 18, 60, 16);
        menu = new NineButton("메인 메뉴", Style.BLUE, 164, 18, 60, 16);
    }

    @Override
    protected void update(float delta, Pointer p) {
        for (int i = 0; i < p.keys().size; i++)
            if (p.keys().get(i) == Input.Keys.ESCAPE) { game.go(new MainMenuScreen(game)); return; }
        if (again.update(p)) onAgain();
        else if (menu.update(p)) game.go(new MainMenuScreen(game));
    }

    @Override
    protected void draw(SpriteBatch batch) {
        batch.draw(game.art().tex(pixeltower.game.Tiers.background(shift.loadout().tier, shift.loadout().night)), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/window_frame.png"), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/console_panel.png"), 0, 0);
        rect(batch, 0, 0, PixelViewport.WIDTH, PixelViewport.HEIGHT, DIM);
        drawHeader(batch);
        drawStats(batch, 92);
        BitmapFont font = game.fonts().ui();
        again.draw(batch, game.art(), font);
        menu.draw(batch, game.art(), font);
    }

    /** 첫 번째 버튼 */
    protected abstract void onAgain();

    /** 제목과 (있으면) 사고 경위 */
    protected abstract void drawHeader(SpriteBatch batch);

    private void drawStats(SpriteBatch batch, float top) {
        String[] lines = {
                "근무 " + Shift.clock(shift.rules(), 0) + " ~ " + shift.clock(),
                "처리 " + (shift.landed() + shift.tookOff()) + "대  (착륙 " + shift.landed() + " · 이륙 " + shift.tookOff() + ")",
                "긴급 처리 " + shift.emergenciesHandled() + "  ·  복행 " + shift.goArounds(),
                "코인 " + shift.coins(),
        };
        for (int i = 0; i < lines.length; i++)
            small(batch, game.fonts().ui(), lines[i], 0, top - i * 9, PixelViewport.WIDTH, Align.center, TEXT);
    }
}
