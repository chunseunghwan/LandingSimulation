package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.GameRules;
import pixeltower.game.Shift;
import pixeltower.render.PixelViewport;

/**
 * 근무 종료 (사고 없이 마지막 틱까지): 이번 근무 기록과 다음 근무 버튼.
 * M4에서 결산 화면(등급·SP·업그레이드)으로 대체된다.
 */
public class ShiftEndScreen extends ShiftSummaryScreen {
    private static final Color TITLE = new Color(0.55f, 1f, 0.6f, 1f);

    public ShiftEndScreen(PixelTowerGame game, Shift shift) { super(game, shift, "다음 근무"); }

    /** 스크린샷용: 시드 1 근무를 자동 플레이어로 끝까지 진행 */
    public static ShiftEndScreen demo(PixelTowerGame game) {
        Shift s = new Shift(GameRules.base(), 1);
        DemoBot.run(s, s.rules().shiftTicks());
        return new ShiftEndScreen(game, s);
    }

    @Override
    protected void drawHeader(SpriteBatch batch) {
        game.fonts().ui().setColor(TITLE);
        game.fonts().ui().draw(batch, "근무 종료", 0, 150, PixelViewport.WIDTH, Align.center, false);
        game.fonts().ui().setColor(Color.WHITE);
        small(batch, game.fonts().ui(), "무사고 근무 완료", 0, 132, PixelViewport.WIDTH, Align.center,
                new Color(0.85f, 0.9f, 1f, 1f));
    }
}
