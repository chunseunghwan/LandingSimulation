package pixeltower.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.PixelViewport;
import pixeltower.render.Pointer;

/** 메인 메뉴: 게임 하기 / 이어하기 / 시뮬레이션 / 설정 / 종료 */
public class MainMenuScreen extends BaseScreen {
    static final float BTN_W = 108, BTN_H = 16, BTN_X = 106, FIRST_TOP = 70, GAP = 18;

    private final NineButton play, cont, sim, settings, quit;
    private final NineButton[] buttons;

    public MainMenuScreen(PixelTowerGame game) {
        super(game);
        play = button("게임 하기", Style.BLUE, 0);
        cont = button("이어하기", Style.BLUE, 1);
        sim = button("시뮬레이션", Style.GREEN, 2);
        settings = button("설정", Style.BLUE, 3);
        quit = button("종료", Style.RED, 4);
        cont.enabled = settings.enabled = false;   // 이어하기(M5)·설정(M7)은 다음 마일스톤
        buttons = new NineButton[]{play, cont, sim, settings, quit};
    }

    /** i번째 버튼: 위에서 FIRST_TOP + i*GAP (내부 좌표는 아래가 0이라 뒤집는다) */
    private static NineButton button(String label, Style style, int i) {
        float top = FIRST_TOP + i * GAP;
        return new NineButton(label, style, BTN_X, PixelViewport.HEIGHT - top - BTN_H, BTN_W, BTN_H);
    }

    @Override
    protected void update(float delta, Pointer p) {
        for (NineButton b : buttons) {
            if (!b.update(p)) continue;
            if (b == play) game.go(new PlayScreen(game, System.nanoTime()));
            else if (b == sim) game.go(new SimulationMenuScreen(game));
            else if (b == quit) Gdx.app.exit();
            return;
        }
    }

    @Override
    protected void draw(SpriteBatch batch) {
        batch.draw(game.art().tex("backgrounds/main_menu_bg.png"), 0, 0);
        Texture logo = game.art().tex("ui/logo.png");
        batch.draw(logo, (PixelViewport.WIDTH - logo.getWidth()) / 2f, PixelViewport.HEIGHT - 10 - logo.getHeight());

        BitmapFont font = game.fonts().ui();
        for (NineButton b : buttons) b.draw(batch, game.art(), font);
        font.setColor(new Color(1f, 0.85f, 0.4f, 1f));
        font.draw(batch, "준비 중", cont.x + cont.w + 4, cont.y + 13);

        font.setColor(new Color(0.85f, 0.9f, 1f, 1f));
        font.draw(batch, "공항 이착륙 시뮬레이션 · Baseline vs LRU", 0, 12, PixelViewport.WIDTH, Align.center, false);
        font.setColor(Color.WHITE);
    }
}
