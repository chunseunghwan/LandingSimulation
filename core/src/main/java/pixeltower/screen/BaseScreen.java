package pixeltower.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import pixeltower.PixelTowerGame;
import pixeltower.render.Pointer;

/**
 * 화면 공통 틀. libGDX Screen의 render(delta)는 매 프레임 호출된다 (delta = 지난 프레임부터 흐른 초).
 * 여기서는 update(입력·상태) → 화면 지우기 → draw(그리기) 순서로 나눈다.
 * SpriteBatch는 begin()~end() 사이에 모아서 한 번에 GPU로 보낸다.
 */
public abstract class BaseScreen extends ScreenAdapter {
    protected final PixelTowerGame game;

    protected BaseScreen(PixelTowerGame game) { this.game = game; }

    protected abstract void update(float delta, Pointer p);
    protected abstract void draw(SpriteBatch batch);

    @Override
    public final void render(float delta) {
        update(delta, game.pointer());
        if (game.getScreen() != this) return;          // update에서 화면이 바뀜
        ScreenUtils.clear(0.03f, 0.03f, 0.06f, 1f);     // 레터박스 색
        game.viewport().apply();
        SpriteBatch batch = game.batch();
        batch.setProjectionMatrix(game.viewport().getCamera().combined);
        batch.begin();
        draw(batch);
        batch.end();
    }
}
