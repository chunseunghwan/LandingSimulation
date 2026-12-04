package pixeltower.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.model.Statistics;
import pixeltower.policy.BaselinePolicy;
import pixeltower.policy.LruPolicy;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.Pointer;
import pixeltower.render.TextScrollView;
import pixeltower.sim.Export;
import pixeltower.sim.SimulationReport;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 과제 출력 화면: SimulationReport의 과제 형식 출력을 스크롤 텍스트로 보여 준다.
 * 옵션은 시뮬레이션 시간과 알고리즘만 (도착 0~3대, 10단위 시간마다 주기 출력, 실행마다 랜덤 — 과제 조건 고정).
 */
public class ReportScreen extends BaseScreen {
    static final int MIN_STEPS = 1, MAX_STEPS = 5000, INTERVAL = 10, MAX_PER_STEP = 3;
    private static final Color BAR_BG = new Color(0.06f, 0.09f, 0.16f, 1f);
    private static final Color LABEL = new Color(0.7f, 0.8f, 0.95f, 1f);
    private static final Color OK = new Color(0.6f, 0.95f, 0.6f, 1f);
    private static final Color ERR = new Color(1f, 0.45f, 0.4f, 1f);

    private int steps = 100;
    private boolean lru;
    private volatile boolean running;
    private String text = "";
    private boolean hasResult;
    private Map<String, Statistics> lastCompare;     // CSV 저장용 (비교 실행 후에만)
    private String status = "실행을 누르면 과제 형식으로 출력합니다.";
    private Color statusColor = LABEL;

    private final NineButton minus, plus, base, lruBtn, run, compare, txt, csv, back;
    private final NineButton[] buttons;
    private final TextScrollView view;

    /** autorun: null(대기), "run"(Baseline 실행), "compare"(비교 실행) — 스크린샷 검증용 */
    public ReportScreen(PixelTowerGame game, String autorun) {
        super(game);
        float top = 164;
        minus = new NineButton("-", Style.BLUE, 44, top, 14, 14);
        plus = new NineButton("+", Style.BLUE, 86, top, 14, 14);
        base = new NineButton("Baseline", Style.BLUE, 104, top, 56, 14);
        lruBtn = new NineButton("LRU", Style.GRAY, 160, top, 32, 14);
        run = new NineButton("실행", Style.GREEN, 198, top, 36, 14);
        compare = new NineButton("비교", Style.GREEN, 236, top, 36, 14);
        back = new NineButton("뒤로", Style.RED, 280, top, 36, 14);
        txt = new NineButton("TXT 저장", Style.BLUE, 4, 3, 58, 14);
        csv = new NineButton("CSV 저장", Style.BLUE, 64, 3, 58, 14);
        buttons = new NineButton[]{minus, plus, base, lruBtn, run, compare, back, txt, csv};
        view = new TextScrollView(4, 21, 312, 139, game.fonts().mono());
        refreshButtons();
        if ("run".equals(autorun)) startRun();
        else if ("compare".equals(autorun)) startCompare();
    }

    private void refreshButtons() {
        base.style = lru ? Style.GRAY : Style.BLUE;
        lruBtn.style = lru ? Style.BLUE : Style.GRAY;
        for (NineButton b : new NineButton[]{minus, plus, base, lruBtn, run, compare}) b.enabled = !running;
        txt.enabled = !running && hasResult;
        csv.enabled = !running && lastCompare != null;
    }

    private SimulationReport.Options options() {
        return new SimulationReport.Options(new Random().nextLong(), steps, INTERVAL, MAX_PER_STEP);
    }

    private void startRun() {
        SimulationReport.Options o = options();
        boolean useLru = lru;
        launch(() -> capture(out -> SimulationReport.run(o, useLru ? new LruPolicy() : new BaselinePolicy(), out)), null);
    }

    private void startCompare() {
        SimulationReport.Options o = options();
        @SuppressWarnings("unchecked") Map<String, Statistics>[] holder = new Map[1];
        launch(() -> capture(out -> {
            holder[0] = SimulationReport.compareStats(o);
            SimulationReport.printCompareTable(o, holder[0], out);
        }), holder);
    }

    /**
     * 시뮬레이션은 별도 스레드에서 문자열로 만든다 (5000단위 시간이면 몇 초 걸려 화면이 멈추지 않게).
     * libGDX는 렌더 스레드에서만 화면(GL)을 다룰 수 있으므로, 결과 반영은 Gdx.app.postRunnable로 렌더 스레드에 넘긴다.
     */
    private void launch(java.util.function.Supplier<String> job, Map<String, Statistics>[] compareHolder) {
        running = true;
        status = "실행 중…";
        statusColor = LABEL;
        refreshButtons();
        Thread t = new Thread(() -> {
            try {
                String r = job.get();
                Gdx.app.postRunnable(() -> finish(r, compareHolder == null ? null : compareHolder[0], null));
            } catch (RuntimeException e) {
                String msg = e.toString();
                Gdx.app.postRunnable(() -> finish(null, null, "실행 실패: " + msg));
            }
        }, "simulation");
        t.setDaemon(true);
        t.start();
    }

    private void finish(String result, Map<String, Statistics> cmp, String error) {
        running = false;
        if (error != null) {
            status = error;
            statusColor = ERR;
        } else {
            text = result;
            hasResult = true;
            lastCompare = cmp;
            List<String> lines = text.lines().toList();
            view.setLines(lines);
            view.model().toTop();
            status = "완료: " + lines.size() + "줄";
            statusColor = OK;
        }
        refreshButtons();
    }

    private static String capture(java.util.function.Consumer<PrintStream> body) {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        body.accept(new PrintStream(buf, true, StandardCharsets.UTF_8));
        return buf.toString(StandardCharsets.UTF_8);
    }

    private void save(boolean asCsv) {
        try {
            Path f = asCsv ? Export.writeCsv(Export.exportsDir(), "compare", lastCompare)
                    : Export.writeText(Export.exportsDir(), lastCompare != null ? "compare" : "report", text);
            status = "저장됨: " + f;
            statusColor = OK;
        } catch (Exception e) {
            status = "저장 실패: " + e.getMessage();
            statusColor = ERR;
        }
    }

    private void changeSteps(int dir) {
        boolean shift = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        int d = (shift ? 100 : 10) * dir;
        int next = steps == MIN_STEPS && d > 0 ? d : steps + d;   // 1에서 +10 → 10
        steps = Math.max(MIN_STEPS, Math.min(MAX_STEPS, next));
    }

    @Override
    protected void update(float delta, Pointer p) {
        view.update(p);
        for (NineButton b : buttons) {
            if (!b.update(p)) continue;
            if (b == minus) changeSteps(-1);
            else if (b == plus) changeSteps(1);
            else if (b == base) lru = false;
            else if (b == lruBtn) lru = true;
            else if (b == run) startRun();
            else if (b == compare) startCompare();
            else if (b == txt) save(false);
            else if (b == csv) save(true);
            else if (b == back) { game.go(new SimulationMenuScreen(game)); return; }
            refreshButtons();
        }
        if (p.keys().contains(Input.Keys.ESCAPE)) game.go(new SimulationMenuScreen(game));
    }

    @Override
    public boolean readyForScreenshot() { return hasResult && !running; }

    @Override
    protected void draw(SpriteBatch batch) {
        rect(batch, 0, 0, 320, 180, new Color(0.02f, 0.03f, 0.06f, 1f));
        rect(batch, 0, 161, 320, 19, BAR_BG);
        rect(batch, 0, 0, 320, 19, BAR_BG);

        BitmapFont font = game.fonts().ui();
        small(batch, font, "시뮬레이션", 2, 177, 0, Align.left, LABEL);
        small(batch, font, "시간", 2, 171, 0, Align.left, LABEL);
        font.draw(batch, String.valueOf(steps), 58, 175, 28, Align.center, false);
        for (NineButton b : buttons) b.draw(batch, game.art(), font);

        view.draw(batch, game.art(), game.fonts().mono(), game.viewport(), game.viewport().hiResCamera());
        small(batch, font, status, 126, 14, 190, Align.left, statusColor);
        if (!hasResult && !running)
            small(batch, font, "Shift+[-]/[+] = 100 단위 · 휠/PgUp/PgDn/Home/End 스크롤", 126, 7, 190, Align.left, LABEL);
    }
}
