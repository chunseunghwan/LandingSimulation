package pixeltower.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;

/**
 * 44×14 버튼 이미지를 가로로 늘려 그리는 버튼. 좌우 4px(테두리)는 그대로, 가운데만 늘린다(3분할).
 * 세로는 늘리지 않고 원래 높이(14px)로 슬롯 가운데에 그린다 (픽셀이 찌그러지지 않게).
 * 좌표는 내부 좌표, (x, y) = 왼쪽 아래.
 */
public class NineButton {
    public enum Style { BLUE, GREEN, RED, GRAY }
    private static final int EDGE = 4;

    public float x, y, w, h;
    public String label;
    public Style style;
    public boolean enabled = true;
    private boolean hover, pressed;

    public NineButton(String label, Style style, float x, float y, float w, float h) {
        this.label = label; this.style = style;
        this.x = x; this.y = y; this.w = w; this.h = h;
    }

    public boolean contains(float ix, float iy) {
        return ix >= x && ix < x + w && iy >= y && iy < y + h;
    }

    /** 입력 갱신. 버튼 위에서 눌렀다가 버튼 위에서 떼면 true (클릭) */
    public boolean update(Pointer p) {
        float mx = p.x(), my = p.y();
        hover = enabled && contains(mx, my);
        if (!enabled) { pressed = false; return false; }
        if (p.justPressed() && hover) pressed = true;
        boolean clicked = false;
        if (p.justReleased()) {
            clicked = pressed && hover;
            pressed = false;
        }
        return clicked;
    }

    public void draw(SpriteBatch batch, Art art, BitmapFont font) {
        String name = switch (enabled ? style : Style.GRAY) {
            case BLUE -> "blue"; case GREEN -> "green"; case RED -> "red"; case GRAY -> "gray";
        };
        boolean down = pressed && hover;
        Texture t = art.tex("ui/button_" + name + (down ? "_pressed" : "") + ".png");
        int tw = t.getWidth(), th = t.getHeight();
        float by = (float) Math.floor(y + (h - th) / 2f);
        float mid = Math.max(0, w - 2 * EDGE);

        Color old = batch.getColor().cpy();
        if (hover && !down) batch.setColor(1.15f, 1.15f, 1.15f, 1f);   // 마우스를 올리면 살짝 밝게
        batch.draw(new TextureRegion(t, 0, 0, EDGE, th), x, by, EDGE, th);
        batch.draw(new TextureRegion(t, EDGE, 0, tw - 2 * EDGE, th), x + EDGE, by, mid, th);
        batch.draw(new TextureRegion(t, tw - EDGE, 0, EDGE, th), x + EDGE + mid, by, EDGE, th);
        batch.setColor(old);

        font.setColor(enabled ? Color.WHITE : new Color(0.3f, 0.32f, 0.4f, 1f));
        // BitmapFont.draw의 y는 글자 윗선(대문자 높이) 기준 → 버튼 세로 가운데에 맞춘다
        float ty = Math.round(by + (th + font.getCapHeight()) / 2f) - 1 + (down ? -1 : 0);   // 한글은 대문자보다 1px 높다
        font.draw(batch, label, x, ty, w, Align.center, false);
        font.setColor(Color.WHITE);
    }

    /** 글자 폭 (자동 너비 계산용) */
    public static float textWidth(BitmapFont font, String s) {
        return new GlyphLayout(font, s).width;
    }
}
