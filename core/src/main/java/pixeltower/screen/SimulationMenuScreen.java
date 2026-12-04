package pixeltower.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pixeltower.PixelTowerGame;
import pixeltower.render.Pointer;

/** 시뮬레이션 모드 메뉴 (Task 4에서 채움) */
public class SimulationMenuScreen extends BaseScreen {
    public SimulationMenuScreen(PixelTowerGame game) { super(game); }
    @Override protected void update(float delta, Pointer p) {}
    @Override protected void draw(SpriteBatch batch) {
        batch.draw(game.art().tex("backgrounds/main_menu_bg.png"), 0, 0);
    }
}
