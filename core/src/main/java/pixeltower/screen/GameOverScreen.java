package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.GameRules;
import pixeltower.game.Shift;
import pixeltower.render.PixelViewport;

/** 게임 오버: GAME OVER 글자, 사고 경위("10:32 KE402 연료 부족, 미배정"), 이번 근무 기록 */
public class GameOverScreen extends ShiftSummaryScreen {
    private static final Color REASON = new Color(1f, 0.55f, 0.5f, 1f);

    public GameOverScreen(PixelTowerGame game, Shift shift) { super(game, shift, "다시 하기"); }

    /** 스크린샷용: 시드 1 근무를 카드를 무시한 채 사고까지 진행 */
    public static GameOverScreen demo(PixelTowerGame game) {
        Shift s = new Shift(GameRules.base(), 1);
        while (!s.over()) s.step();
        return new GameOverScreen(game, s);
    }

    @Override
    protected void drawHeader(SpriteBatch batch) {
        Texture t = game.art().tex("ui/text_gameover.png");
        batch.draw(t, (PixelViewport.WIDTH - t.getWidth()) / 2f, 138);
        String reason = shift.accident().map(a -> a.text()).orElse("");
        game.fonts().ui().setColor(REASON);
        game.fonts().ui().draw(batch, reason, 0, 128, PixelViewport.WIDTH, Align.center, false);
        game.fonts().ui().setColor(Color.WHITE);
    }
}
