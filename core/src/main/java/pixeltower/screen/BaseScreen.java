package pixeltower.screen;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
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

    /** 스크린샷 모드: 검증할 상태가 준비됐는지 (예: 백그라운드 시뮬레이션 완료). 준비 전에는 프레임을 세지 않는다 */
    public boolean readyForScreenshot() { return true; }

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

    /** 단색 사각형 (내부 좌표) */
    protected void rect(SpriteBatch batch, float x, float y, float w, float h, Color c) {
        Color old = batch.getColor().cpy();
        batch.setColor(c);
        batch.draw(game.art().white(), x, y, w, h);
        batch.setColor(old);
    }

    /**
     * 절반 크기 글자: 640×360 카메라로 바꿔 그린 뒤 원래 카메라로 되돌린다.
     * (x, yTop)은 내부 320×180 좌표, width > 0이면 그 폭 안에서 align 정렬.
     */
    protected void small(SpriteBatch batch, BitmapFont font, String text, float x, float yTop,
                         float width, int align, Color c) {
        batch.setProjectionMatrix(game.viewport().hiResCamera().combined);   // 바꾸면 그때까지 모인 그림을 먼저 그린다
        font.setColor(c);
        font.draw(batch, text, x * 2, yTop * 2, width * 2, align, false);
        font.setColor(Color.WHITE);
        batch.setProjectionMatrix(game.viewport().getCamera().combined);
    }

    protected void small(SpriteBatch batch, String text, float x, float yTop, Color c) {
        small(batch, game.fonts().ui(), text, x, yTop, 0, Align.left, c);
    }
}
