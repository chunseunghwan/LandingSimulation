package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.render.Pointer;

/** 강등 연출 (요청서 v2 §7): 게임 오버 대신. "공항이 국내 공항으로 강등되었습니다" */
final class DemotedOverlay implements TowerScreen.Overlay {
    private final TowerScreen s;
    private final String to;
    private final int locked;
    private float t;

    DemotedOverlay(TowerScreen s, String to, int locked) {
        this.s = s;
        this.to = to;
        this.locked = locked;
        s.game().sfx().play("explosion");
    }

    /** 조사 '으로/로': 받침이 없거나 ㄹ 받침이면 '로' */
    static String euro(String word) {
        char ch = word.charAt(word.length() - 1);
        if (ch < 0xAC00 || ch > 0xD7A3) return "로";
        int jong = (ch - 0xAC00) % 28;
        return jong == 0 || jong == 8 ? "로" : "으로";
    }

    @Override
    public boolean update(float delta, Pointer p) {
        t += delta;
        return t > 1.0f && (p.justPressed() || t > 6f);
    }

    @Override
    public void draw(SpriteBatch batch) {
        float in = Math.min(1, t * 3);
        s.rectPublic(batch, 0, 0, 320, 180, new Color(0.25f, 0.02f, 0.02f, 0.75f * in));
        float w = 220, h = 84, x = 50, y = 50;
        s.rectPublic(batch, x, y, w, h, new Color(0.1f, 0.05f, 0.07f, 0.95f * in));
        s.rectPublic(batch, x, y + h - 2, w, 2, TowerScreen.BAD);
        BitmapFont font = s.font();
        float shake = t < 0.4f ? (float) Math.sin(t * 60) * 2 : 0;
        font.setColor(new Color(1f, 0.4f, 0.35f, in));
        font.draw(batch, "강등", x + shake, y + h - 8, w, Align.center, false);
        font.setColor(Color.WHITE);
        s.smallPublic(batch, "평판이 바닥나 공항이 " + to + euro(to) + " 강등되었습니다", x, y + h - 30, w, Align.center, TowerScreen.TEXT);
        if (locked > 0) s.smallPublic(batch, "등급 상한을 넘는 활주로 " + locked + "개 일시 폐쇄 (다시 승급하면 열림)", x, y + h - 42, w, Align.center, TowerScreen.DIM);
        s.smallPublic(batch, "평판 " + s.career.rep + "에서 다시 시작", x, y + h - 54, w, Align.center, TowerScreen.REP);
        if (t > 1.0f) s.smallPublic(batch, "클릭해서 계속", x, y + 12, w, Align.center, TowerScreen.DIM);
    }
}
