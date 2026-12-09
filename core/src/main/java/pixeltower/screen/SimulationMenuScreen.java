package pixeltower.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.PixelViewport;
import pixeltower.render.Pointer;

/** 시뮬레이션 모드 메뉴: 과제 출력 보기 / 실시간 비교 / 메인으로 */
public class SimulationMenuScreen extends BaseScreen {
    private static final Color PANEL = new Color(0.03f, 0.05f, 0.1f, 0.85f);
    private static final Color DIM = new Color(0.75f, 0.82f, 0.95f, 1f);

    private final NineButton report, live, back;
    private final NineButton[] buttons;

    public SimulationMenuScreen(PixelTowerGame game) {
        super(game);
        float x = 96, w = 128;
        report = new NineButton("과제 출력 보기", Style.GREEN, x, 98, w, 16);
        live = new NineButton("실시간 비교", Style.BLUE, x, 76, w, 16);
        back = new NineButton("메인으로", Style.RED, x, 38, w, 16);
        buttons = new NineButton[]{report, live, back};
    }

    @Override
    protected void update(float delta, Pointer p) {
        for (NineButton b : buttons) {
            if (!b.update(p)) continue;
            if (b == report) game.go(new ReportScreen(game, null));
            else if (b == live) game.go(new LiveCompareScreen(game, null));
            else game.go(new MainMenuScreen(game));
            return;
        }
    }

    @Override
    protected void draw(SpriteBatch batch) {
        batch.draw(game.art().tex("backgrounds/main_menu_bg.png"), 0, 0);
        rect(batch, 60, 30, 200, 128, PANEL);
        BitmapFont font = game.fonts().ui();
        font.draw(batch, "시뮬레이션 모드", 0, 150, PixelViewport.WIDTH, Align.center, false);
        small(batch, font, "공항 이착륙 시뮬레이션 과제 · Baseline vs LRU 알고리즘",
                0, 134, PixelViewport.WIDTH, Align.center, DIM);
        small(batch, font, "과제 형식 출력(매 시간 사건, 주기 출력, 긴급·사고 비율)과 비교표",
                0, 124, PixelViewport.WIDTH, Align.center, DIM);
        small(batch, font, "같은 도착 비행기로 두 알고리즘을 나란히 실행",
                0, 73, PixelViewport.WIDTH, Align.center, DIM);
        for (NineButton b : buttons) b.draw(batch, game.art(), font);
    }
}
