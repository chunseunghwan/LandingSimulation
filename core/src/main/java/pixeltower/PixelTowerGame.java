package pixeltower;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import pixeltower.render.Art;
import pixeltower.render.Fonts;
import pixeltower.render.PixelScreenViewport;
import pixeltower.render.Pointer;
import pixeltower.render.Sfx;
import pixeltower.game.Career;
import pixeltower.game.SaveStore;
import pixeltower.screen.*;

import java.util.zip.Deflater;

/**
 * 게임 본체. libGDX의 Game = "현재 Screen 하나를 골라 매 프레임 render()를 불러 주는" 클래스.
 * 여러 화면이 함께 쓰는 SpriteBatch(그리기 묶음), 폰트, 텍스처, 뷰포트, 입력을 여기서 한 번만 만든다.
 */
public class PixelTowerGame extends Game {

    /** 실행 옵션. screenshotPath가 있으면 frames 프레임을 그린 뒤 PNG로 저장하고 종료 (화면 검증용) */
    public record LaunchOptions(String screenshotPath, String screen, int frames) {
        public static LaunchOptions normal() { return new LaunchOptions(null, "menu", 0); }
        public boolean screenshot() { return screenshotPath != null; }
    }

    private final LaunchOptions options;
    private SpriteBatch batch;
    private Fonts fonts;
    private Art art;
    private PixelScreenViewport viewport;
    private Pointer pointer;
    private Sfx sfx;
    private SaveStore saveStore;
    private int frame;
    private float shotWait;

    public PixelTowerGame() { this(LaunchOptions.normal()); }
    public PixelTowerGame(LaunchOptions options) { this.options = options; }

    /** libGDX가 창과 OpenGL을 준비한 뒤 한 번 호출 (생성자에서는 GL을 쓸 수 없다) */
    @Override
    public void create() {
        batch = new SpriteBatch();
        fonts = new Fonts();
        art = new Art();
        viewport = new PixelScreenViewport();
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        pointer = new Pointer();
        sfx = new Sfx();
        sfx.setMuted(options.screenshot());
        saveStore = options.screenshot()
                ? new SaveStore(java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "pixeltower-screenshot-save.properties"))
                : SaveStore.standard();
        Gdx.input.setInputProcessor(pointer);
        setScreen(screenFor(options.screen()));
    }

    /**
     * 이름으로 시작 화면 고르기 (--screen 옵션). 스크린샷 모드에서는 그 화면이 검증용 상태를 만든다.
     */
    protected Screen screenFor(String name) {
        return switch (name == null ? "menu" : name) {
            case "sim" -> new SimulationMenuScreen(this);
            case "report" -> new ReportScreen(this, "run");
            case "report-compare" -> new ReportScreen(this, "compare");
            case "live" -> new LiveCompareScreen(this, "live");
            case "live-done" -> new LiveCompareScreen(this, "live-done");
            // 게임: 스크린샷 모드면 시드 1의 검증용 상태(멈춤), 아니면 바로 플레이
            case "play", "play-select", "play-incident", "play-bino" -> options.screenshot() ? new PlayScreen(this, 1, name) : new BriefingScreen(this, new Career(System.nanoTime()));
            case "gameover" -> GameOverScreen.demo(this);
            case "briefing" -> BriefingScreen.demo(this);
            case "settlement", "shift-end" -> SettlementScreen.demo(this);
            case "upgrade" -> UpgradeScreen.demo(this);
            case "tierup" -> TierUpScreen.demo(this);
            case "ending" -> EndingScreen.demo(this);
            default -> new MainMenuScreen(this);
        };
    }

    /** 화면 전환: 이전 화면은 dispose */
    public void go(Screen next) {
        Screen old = getScreen();
        setScreen(next);
        if (old != null) old.dispose();
    }

    @Override
    public void render() {
        super.render();          // 현재 Screen.render(delta)
        pointer.endFrame();
        if (options.screenshot() && screenshotReady() && ++frame >= Math.max(1, options.frames())) {
            saveScreenshot(options.screenshotPath());
            Gdx.app.exit();
        }
    }

    /** 화면이 검증 상태를 준비했는지. 20초가 지나도 준비되지 않으면 그대로 찍는다 (멈춤 방지) */
    private boolean screenshotReady() {
        shotWait += Gdx.graphics.getDeltaTime();
        boolean ready = !(getScreen() instanceof BaseScreen b) || b.readyForScreenshot();
        if (!ready && shotWait > 20f) {
            Gdx.app.error("PixelTower", "screen not ready after 20s, saving anyway");
            return true;
        }
        return ready;
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;   // 최소화
        viewport.update(width, height, true);
        super.resize(width, height);
    }

    /** 방금 그린 프레임(백 버퍼)을 PNG로 저장. OpenGL은 아래→위 순서이고, writePNG(flipY=true)가 뒤집어 저장한다 */
    private void saveScreenshot(String path) {
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        byte[] px = ScreenUtils.getFrameBufferPixels(0, 0, w, h, false);
        for (int i = 3; i < px.length; i += 4) px[i] = (byte) 255;   // 알파를 불투명으로
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        BufferUtils.copy(px, 0, pm.getPixels(), px.length);
        PixmapIO.writePNG(Gdx.files.absolute(path), pm, Deflater.DEFAULT_COMPRESSION, true);
        pm.dispose();
        Gdx.app.log("PixelTower", "screenshot saved: " + path);
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        batch.dispose();
        fonts.dispose();
        art.dispose();
        sfx.dispose();
    }

    public SpriteBatch batch()             { return batch; }
    public Fonts fonts()                   { return fonts; }
    public Art art()                       { return art; }
    public PixelScreenViewport viewport()  { return viewport; }
    public Pointer pointer()               { return pointer; }
    public Sfx sfx()                       { return sfx; }
    public SaveStore saveStore()           { return saveStore; }
    public LaunchOptions options()         { return options; }
}
