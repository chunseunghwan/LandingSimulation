package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pixeltower.PixelTowerGame;
import pixeltower.game.Career;
import pixeltower.game.Tiers;
import pixeltower.render.PixelViewport;
import pixeltower.render.PlayLayout;

/** 커리어 화면 공통 배경: 등급 배경 + 창틀 + 콘솔을 어둡게 */
final class CareerBackdrop {
    private CareerBackdrop() {}

    static void draw(PixelTowerGame game, SpriteBatch batch, int tier, boolean night, float dim) {
        batch.draw(game.art().tex(Tiers.background(tier, night)), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/window_frame.png"), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/console_panel.png"), 0, 0);
        Color old = batch.getColor().cpy();
        batch.setColor(0, 0, 0, dim);
        batch.draw(game.art().white(), 0, 0, PixelViewport.WIDTH, PixelViewport.HEIGHT);
        batch.setColor(old);
    }

    static void draw(PixelTowerGame game, SpriteBatch batch, Career c, float dim) {
        draw(game, batch, c.tier, c.night(), dim);
    }

    /** 저장 (스크린샷 모드에서는 임시 파일) */
    static void save(PixelTowerGame game, Career c) {
        try { game.saveStore().save(c); } catch (RuntimeException e) { com.badlogic.gdx.Gdx.app.error("PixelTower", "save failed", e); }
    }
}
