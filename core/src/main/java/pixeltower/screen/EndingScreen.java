package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.Career;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.Pointer;

/** 엔딩: 메가 허브 달성. 기록 요약 뒤 계속 플레이 */
public class EndingScreen extends BaseScreen {
    private final Career career;
    private final NineButton cont = new NineButton("계속 플레이", Style.GREEN, 120, 14, 80, 16);
    private float t;

    public EndingScreen(PixelTowerGame game, Career career) {
        super(game);
        this.career = career;
    }

    public static EndingScreen demo(PixelTowerGame game) {
        Career c = new Career(1);
        c.tier = 6; c.bestTier = 6; c.shiftNo = 48; c.totalSorties = 22400; c.longestStreak = 17;
        return new EndingScreen(game, c);
    }

    @Override
    protected void update(float delta, Pointer p) {
        t += delta;
        boolean go = cont.update(p);
        for (int i = 0; i < p.keys().size; i++) if (p.keys().get(i) == Input.Keys.ENTER) go = true;
        if (go) game.go(new UpgradeScreen(game, career));
    }

    @Override
    protected void draw(SpriteBatch batch) {
        CareerBackdrop.draw(game, batch, 6, (int) (t / 4) % 2 == 1, 0.45f);
        BitmapFont font = game.fonts().ui();
        for (int i = 0; i < 24; i++) {                       // 축하 불꽃 점
            float x = (i * 53 + t * 30 * (1 + i % 3)) % 320, y = 180 - ((i * 37 + t * 40 * (1 + i % 2)) % 110);
            rect(batch, x, y, 2, 2, i % 3 == 0 ? Color.GOLD : i % 3 == 1 ? Color.ORANGE : Color.WHITE);
        }
        rect(batch, 40, 40, 240, 120, new Color(0, 0, 0, 0.6f));
        font.setColor(Color.GOLD);
        font.draw(batch, "메가 허브 달성!", 0, 150, 320, Align.center, false);
        font.setColor(Color.WHITE);
        Color c = new Color(0.85f, 0.9f, 1f, 1f);
        String[] lines = {
                "저급 공항에서 시작해 활주로 8개의 메가 허브까지.",
                "",
                "근무 " + (career.shiftNo - 1) + "회",
                "누적 처리 " + String.format("%,d", career.totalSorties) + "대",
                "최장 연속 무사고 " + career.longestStreak + "회",
                "",
                "관제탑은 계속 돌아간다. 업그레이드를 마저 채워 보자."};
        for (int i = 0; i < lines.length; i++) small(batch, font, lines[i], 0, 132 - i * 10, 320, Align.center, c);
        cont.draw(batch, game.art(), font);
    }
}
