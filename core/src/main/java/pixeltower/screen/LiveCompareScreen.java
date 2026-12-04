package pixeltower.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pixeltower.PixelTowerGame;
import pixeltower.render.Pointer;

/** 2분할 실시간 비교 (Task 5에서 채움) */
public class LiveCompareScreen extends BaseScreen {
    public LiveCompareScreen(PixelTowerGame game, String autorun) { super(game); }
    @Override protected void update(float delta, Pointer p) {
        if (p.justPressed()) game.go(new SimulationMenuScreen(game));
    }
    @Override protected void draw(SpriteBatch batch) {
        game.fonts().ui().draw(batch, "준비 중", 140, 95);
    }
}
