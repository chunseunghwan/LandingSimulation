package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.render.Pointer;
import pixeltower.tower.Career;

/** "Day N 완료" 연출 (요청서 v2 §2): 2~3초 보여 주고 바로 다음 날. 클릭하면 건너뛴다 */
final class DayOverlay implements TowerScreen.Overlay {
    private final TowerScreen s;
    private final Career.DaySummary sum;
    private final float length;
    private float t;

    DayOverlay(TowerScreen s, Career.DaySummary sum, float length) {
        this.s = s;
        this.sum = sum;
        this.length = length;
    }

    @Override
    public boolean update(float delta, Pointer p) {
        t += delta;
        return t >= length || (t > 0.4f && p.justPressed());
    }

    @Override
    public void draw(SpriteBatch batch) {
        float in = Math.min(1, t * 4);
        s.rectPublic(batch, 0, 0, 320, 180, new Color(0.02f, 0.03f, 0.08f, 0.75f * in));
        float w = 180, h = 114, x = (320 - w) / 2, y = 34;
        s.rectPublic(batch, x, y, w, h, new Color(0.08f, 0.1f, 0.18f, 0.95f * in));
        s.rectPublic(batch, x, y + h - 2, w, 2, TowerScreen.GOLD);
        BitmapFont font = s.font();
        font.setColor(new Color(1f, 0.9f, 0.5f, in));
        font.draw(batch, "Day " + sum.day() + " 완료!", x, y + h - 8, w, Align.center, false);
        font.setColor(Color.WHITE);
        String[][] rows = {
                {"처리", sum.processed() + "대"},
                {"번 골드", sign(sum.goldEarned())},
                {"평판 변화", sign(sum.repDelta())},
                {"하루 마감 보너스", sum.bonus() > 0 ? "+" + sum.bonus() : "-"},
                {"직원 급여", sum.wage() > 0 ? "−" + sum.wage() : "-"},
                {"무사고", sum.cleanSp() > 0 ? sum.cleanStreak() + "일 연속 · SP +" + sum.cleanSp() + " · 평판 +" + String.format("%,d", sum.cleanRep()) : "사고 있음 (연속 끊김)"},
                {"SP", "+" + sum.sp()},
        };
        float ry = y + h - 30;
        for (int i = 0; i < rows.length; i++) {
            if (t < 0.25f + i * 0.18f) break;                 // 한 줄씩 나타난다
            Color c = i == 6 ? TowerScreen.GOOD : i == 5 ? (sum.cleanSp() > 0 ? TowerScreen.GOOD : TowerScreen.BAD) : i == 1 ? TowerScreen.GOLD : i == 2 ? TowerScreen.REP : TowerScreen.TEXT;
            s.smallPublic(batch, rows[i][0], x + 16, ry, 0, Align.left, TowerScreen.DIM);
            s.smallPublic(batch, rows[i][1], x + w - 16 - 80, ry, 80, Align.right, c);
            ry -= 10;
        }
        s.smallPublic(batch, "Day " + (sum.day() + 1) + " 시작…", x, y + 9, w, Align.center, TowerScreen.DIM);
    }

    private static String sign(int v) { return (v >= 0 ? "+" : "−") + String.format("%,d", Math.abs(v)); }
}
