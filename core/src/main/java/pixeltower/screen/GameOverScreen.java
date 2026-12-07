package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.Career;
import pixeltower.game.GameRules;
import pixeltower.game.Shift;
import pixeltower.render.PixelViewport;

/** 게임 오버: GAME OVER 글자, 사고 경위("10:32 KE402 연료 부족, 미배정"), 이번 근무 기록 */
public class GameOverScreen extends ShiftSummaryScreen {
    private static final Color REASON = new Color(1f, 0.55f, 0.5f, 1f);

    private final Career career;

    public GameOverScreen(PixelTowerGame game, Career career, Shift shift) {
        super(game, shift, "다시 하기");
        this.career = career;
        career.failShift();
        CareerBackdrop.save(game, career);
    }

    /** 스크린샷용: 시드 1 근무를 카드를 무시한 채 사고까지 진행 */
    public static GameOverScreen demo(PixelTowerGame game) {
        Shift s = new Shift(GameRules.base(), 1);
        while (!s.over()) s.step();
        return new GameOverScreen(game, new Career(1), s);
    }

    /** 다시 하기 = 같은 근무 처음부터 (같은 시드, 업그레이드 유지) */
    @Override
    protected void onAgain() { game.go(new BriefingScreen(game, career)); }

    @Override
    protected void drawHeader(SpriteBatch batch) {
        Texture t = game.art().tex("ui/text_gameover.png");
        batch.draw(t, (PixelViewport.WIDTH - t.getWidth()) / 2f, 138);
        String reason = shift.accident().map(a -> a.text()).orElse("");
        game.fonts().ui().setColor(REASON);
        game.fonts().ui().draw(batch, reason, 0, 128, PixelViewport.WIDTH, Align.center, false);
        game.fonts().ui().setColor(Color.WHITE);
        small(batch, game.fonts().ui(), "같은 근무를 처음부터 다시 한다 (업그레이드 유지)", 0, 40, PixelViewport.WIDTH, Align.center,
                new Color(0.6f, 0.65f, 0.75f, 1f));
    }
}
