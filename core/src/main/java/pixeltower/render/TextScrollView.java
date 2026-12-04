package pixeltower.render;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.List;

/**
 * 스크롤 텍스트 상자. 고정폭 폰트를 640×360 카메라(내부 픽셀의 절반 크기)로 그려 한 화면에 더 많은 글자를 보여 준다.
 * 보이는 줄만 그리고(TextScrollModel), 상자 밖으로 나가는 긴 줄은 시저(scissor: GPU가 사각형 밖을 그리지 않게 하는 기능)로 자른다.
 * 조작: 마우스 휠, PgUp/PgDn, Home/End, ↑/↓, 오른쪽 스크롤바 드래그.
 */
public class TextScrollView {
    private static final float BAR_W = 4;
    private static final Color BG = new Color(0.04f, 0.06f, 0.1f, 0.92f);
    private static final Color BORDER = new Color(0.25f, 0.35f, 0.5f, 1f);
    private static final Color TEXT = new Color(0.85f, 0.95f, 0.85f, 1f);
    private static final Color BAR = new Color(0.15f, 0.2f, 0.3f, 1f);
    private static final Color THUMB = new Color(0.5f, 0.65f, 0.85f, 1f);

    private final float x, y, w, h;          // 내부 좌표, (x, y) = 왼쪽 아래
    private final TextScrollModel model;
    private final float lineH;               // 640×360 단위 줄 높이
    private boolean dragging;

    public TextScrollView(float x, float y, float w, float h, BitmapFont mono) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        this.lineH = (float) Math.ceil(mono.getLineHeight());
        int visible = (int) Math.floor((h * 2 - 4) / lineH);
        this.model = new TextScrollModel(List.of(), visible);
    }

    public TextScrollModel model() { return model; }

    public void setLines(List<String> lines) { model.setLines(lines); }

    public void update(Pointer p) {
        float mx = p.x(), my = p.y();
        boolean inside = mx >= x && mx < x + w && my >= y && my < y + h;
        if (inside && p.scroll() != 0) model.scrollBy(Math.round(p.scroll() * 3));
        for (int i = 0; i < p.keys().size; i++) {
            switch (p.keys().get(i)) {
                case Input.Keys.PAGE_DOWN -> model.page(1);
                case Input.Keys.PAGE_UP -> model.page(-1);
                case Input.Keys.HOME -> model.toTop();
                case Input.Keys.END -> model.toBottom();
                case Input.Keys.DOWN -> model.scrollBy(1);
                case Input.Keys.UP -> model.scrollBy(-1);
                default -> { }
            }
        }
        // 스크롤바: 누르면 그 위치로, 누른 채 움직이면 따라감
        float barX = x + w - BAR_W;
        if (p.justPressed() && mx >= barX && mx < x + w && my >= y && my < y + h) dragging = true;
        if (!p.down()) dragging = false;
        if (dragging) model.setFraction(1 - (my - y) / h);
    }

    /** batch는 내부 320×180 카메라로 begin된 상태여야 한다. 끝나면 그 카메라로 되돌려 놓는다 */
    public void draw(SpriteBatch batch, Art art, BitmapFont mono, Viewport viewport, Camera hiRes) {
        Color old = batch.getColor().cpy();
        batch.setColor(BORDER);
        batch.draw(art.white(), x - 1, y - 1, w + 2, h + 2);
        batch.setColor(BG);
        batch.draw(art.white(), x, y, w, h);

        // 스크롤바
        float barX = x + w - BAR_W;
        batch.setColor(BAR);
        batch.draw(art.white(), barX, y, BAR_W, h);
        if (model.size() > model.visibleLines()) {
            float thumbH = Math.max(6, h * model.visibleLines() / (float) model.size());
            float thumbY = y + (h - thumbH) * (1 - (float) model.fraction());
            batch.setColor(THUMB);
            batch.draw(art.white(), barX, thumbY, BAR_W, thumbH);
        }
        batch.setColor(old);

        // 글자: 640×360 카메라, 텍스트 영역 밖은 잘라냄
        batch.setProjectionMatrix(hiRes.combined);
        Rectangle area = new Rectangle(x * 2 + 2, y * 2, (w - BAR_W) * 2 - 4, h * 2);
        Rectangle scissor = new Rectangle();
        ScissorStack.calculateScissors(hiRes, viewport.getScreenX(), viewport.getScreenY(),
                viewport.getScreenWidth(), viewport.getScreenHeight(), batch.getTransformMatrix(), area, scissor);
        batch.flush();
        if (ScissorStack.pushScissors(scissor)) {
            mono.setColor(TEXT);
            float top = (y + h) * 2 - 2;
            for (int i = model.first(); i < model.lastExclusive(); i++) {
                mono.draw(batch, model.line(i), x * 2 + 4, top - (i - model.first()) * lineH);
            }
            mono.setColor(Color.WHITE);
            batch.flush();
            ScissorStack.popScissors();
        }
        batch.setProjectionMatrix(viewport.getCamera().combined);
    }
}
