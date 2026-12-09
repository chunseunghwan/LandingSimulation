package pixeltower.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.model.AirPort;
import pixeltower.model.Statistics;
import pixeltower.render.AirportView;
import pixeltower.render.LineGraph;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.Pointer;
import pixeltower.sim.Export;
import pixeltower.sim.LiveCompare;
import pixeltower.sim.SimulationReport;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 2분할 실시간 비교: 왼쪽 Baseline, 오른쪽 LRU 공항이 같은 도착 비행기로 나란히 진행.
 * 아래는 대기 비행기 수 추이 그래프. 끝나면 비교표(과제 비교표와 같은 9개 지표)와 CSV 저장.
 */
public class LiveCompareScreen extends BaseScreen {
    static final int MIN_STEPS = 1, MAX_STEPS = 5000;
    /** 속도별 단위 시간 길이 (초). 0 = 즉시 */
    static final float[] STEP_SECONDS = {0.5f, 0.125f, 1 / 32f, 0f};
    static final String[] SPEED_NAMES = {"1×", "4×", "16×", "즉시"};
    static final int INSTANT_STEPS_PER_FRAME = 400;   // 즉시 모드에서도 한 프레임에 너무 오래 멈추지 않게

    private static final Color BAR_BG = new Color(0.06f, 0.09f, 0.16f, 1f);
    private static final Color LABEL = new Color(0.7f, 0.8f, 0.95f, 1f);
    private static final Color OK = new Color(0.6f, 0.95f, 0.6f, 1f);
    private static final Color ERR = new Color(1f, 0.45f, 0.4f, 1f);
    private static final Color PANEL = new Color(0.03f, 0.05f, 0.1f, 0.94f);
    private static final Color PANEL_EDGE = new Color(0.3f, 0.42f, 0.6f, 1f);

    private int steps = 200;
    private int speed = 1;
    private boolean running;
    private float acc;                 // 마지막 단위 시간 이후 흐른 시간
    private LiveCompare sim;
    private boolean overlay;
    private String status = "";
    private Color statusColor = LABEL;
    private boolean shotReady = true;

    private final AirportView view = new AirportView();
    private final LineGraph graph = new LineGraph();
    private final NineButton minus, plus, start, speedBtn, again, back, csv, close;
    private final NineButton[] bar;

    /** autorun: null, "live"(200단위 시간을 16×로 절반 진행한 상태), "live-done"(끝까지 진행 + 비교표) */
    public LiveCompareScreen(PixelTowerGame game, String autorun) {
        super(game);
        float top = 164;
        minus = new NineButton("-", Style.BLUE, 44, top, 14, 14);
        plus = new NineButton("+", Style.BLUE, 86, top, 14, 14);
        start = new NineButton("시작", Style.GREEN, 104, top, 58, 14);
        speedBtn = new NineButton("", Style.BLUE, 164, top, 52, 14);
        again = new NineButton("다시", Style.BLUE, 218, top, 36, 14);
        back = new NineButton("뒤로", Style.RED, 280, top, 36, 14);
        csv = new NineButton("CSV 저장", Style.BLUE, 96, 34, 60, 14);
        close = new NineButton("닫기", Style.GRAY, 164, 34, 60, 14);
        bar = new NineButton[]{minus, plus, start, speedBtn, again, back};
        reset();

        if ("live".equals(autorun)) {
            speed = 2;
            while (sim.now() < steps / 2 && !sim.finished()) sim.step();
            acc = STEP_SECONDS[speed] * 0.5f;   // 비행기가 활주로 가운데쯤 있는 순간
        } else if ("live-done".equals(autorun)) {
            while (!sim.finished()) sim.step();
            overlay = true;
            acc = 1;
        }
        refresh();
    }

    private void reset() {
        sim = new LiveCompare(new Random().nextLong(), steps);
        running = false;
        overlay = false;
        acc = 1;
        status = "";
    }

    private void refresh() {
        start.label = sim.finished() ? "결과 보기" : running ? "일시정지" : "시작";
        speedBtn.label = "속도 " + SPEED_NAMES[speed];
        minus.enabled = plus.enabled = !running;
        csv.enabled = sim.finished();
        close.style = Style.GRAY;
    }

    private void changeSteps(int dir) {
        boolean shift = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        int d = (shift ? 100 : 10) * dir;
        int next = steps == MIN_STEPS && d > 0 ? d : steps + d;
        steps = Math.max(MIN_STEPS, Math.min(MAX_STEPS, next));
        reset();
    }

    @Override
    protected void update(float delta, Pointer p) {
        if (overlay) {
            if (csv.update(p)) saveCsv();
            if (close.update(p) || p.keys().contains(Input.Keys.ESCAPE)) overlay = false;
            refresh();
            return;
        }
        for (NineButton b : bar) {
            if (!b.update(p)) continue;
            if (b == minus) changeSteps(-1);
            else if (b == plus) changeSteps(1);
            else if (b == start) {
                if (sim.finished()) overlay = true;
                else running = !running;
            } else if (b == speedBtn) speed = (speed + 1) % STEP_SECONDS.length;
            else if (b == again) reset();
            else if (b == back) { game.go(new SimulationMenuScreen(game)); return; }
        }
        if (p.keys().contains(Input.Keys.SPACE) && !sim.finished()) running = !running;
        if (p.keys().contains(Input.Keys.ESCAPE)) { game.go(new SimulationMenuScreen(game)); return; }

        if (running && !sim.finished()) {
            float dur = STEP_SECONDS[speed];
            if (dur == 0) {
                for (int i = 0; i < INSTANT_STEPS_PER_FRAME && !sim.finished(); i++) sim.step();
                acc = 1;
            } else {
                acc += delta;
                while (acc >= dur && !sim.finished()) {
                    sim.step();
                    acc -= dur;
                }
            }
            if (sim.finished()) {
                running = false;
                overlay = true;
                acc = 1;
            }
        }
        refresh();
    }

    /** 애니메이션 진행 0..1 (빠른 속도에서는 단위 시간 길이에 맞춰 짧아진다) */
    private float animT() {
        float dur = STEP_SECONDS[speed];
        if (dur == 0) return 1;
        return Math.min(1, acc / Math.min(dur, 0.4f));
    }

    private void saveCsv() {
        try {
            Path f = Export.writeCsv(Export.exportsDir(), "live_compare", sim.results());
            status = "저장됨: " + f;
            statusColor = OK;
        } catch (Exception e) {
            status = "저장 실패: " + e.getMessage();
            statusColor = ERR;
        }
    }

    @Override
    public boolean readyForScreenshot() { return shotReady; }

    @Override
    protected void draw(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        rect(batch, 0, 0, 320, 180, new Color(0.02f, 0.03f, 0.06f, 1f));
        rect(batch, 0, 161, 320, 19, BAR_BG);
        small(batch, font, "시뮬레이션", 2, 177, 0, Align.left, LABEL);
        small(batch, font, "시간", 2, 171, 0, Align.left, LABEL);
        font.draw(batch, String.valueOf(steps), 58, 175, 28, Align.center, false);
        for (NineButton b : bar) b.draw(batch, game.art(), font);

        // 두 공항
        float t = animT();
        side(batch, sim.left(), sim.log(false), t, 2, LineGraph.BASELINE);
        side(batch, sim.right(), sim.log(true), t, 162, LineGraph.LRU);

        // 그래프
        float gx = 14, gy = 4, gw = 304, gh = 38;
        graph.draw(batch, game.art().white(), sim.leftHistory(), sim.rightHistory(), sim.steps(), gx, gy, gw, gh);
        int max = LineGraph.axisMax(sim.leftHistory(), sim.rightHistory());
        small(batch, font, String.valueOf(max), 0, gy + gh, 13, Align.right, LABEL);
        small(batch, font, "0", 0, gy + 4, 13, Align.right, LABEL);
        small(batch, font, "대기 비행기 수 (착륙+이륙)", gx + 2, gy + gh + 7, 0, Align.left, LABEL);
        small(batch, font, "— Baseline", 210, gy + gh + 7, 0, Align.left, LineGraph.BASELINE);
        small(batch, font, "— LRU", 270, gy + gh + 7, 0, Align.left, LineGraph.LRU);

        if (overlay) drawOverlay(batch, font);
    }

    private void side(SpriteBatch batch, AirPort ap, List<String> log, float t, float x, Color c) {
        BitmapFont font = game.fonts().ui();
        Statistics s = ap.getStats();
        float y = 54, w = 156, h = 92;
        view.draw(batch, game.art(), ap, log, t, x, y, w, h,
                (text, lx, ly) -> small(batch, font, text, lx, ly, 0, Align.left, Color.WHITE));
        small(batch, font, ap.policyName(), x, 159, 0, Align.left, c);
        small(batch, font, "t=" + sim.now() + (sim.now() > sim.steps() ? " · 잔여 처리" : " / " + sim.steps()),
                x, 159, w, Align.right, LABEL);
        small(batch, font, "대기 착륙 " + ap.waitingLandings() + " · 이륙 " + ap.waitingTakeoffs()
                        + " · 긴급 " + s.getEmergencies() + " · 사고 " + s.getCrashes(),
                x, 152, w, Align.left, LABEL);
    }

    private void drawOverlay(SpriteBatch batch, BitmapFont font) {
        rect(batch, 29, 29, 262, 128, PANEL_EDGE);
        rect(batch, 30, 30, 260, 126, PANEL);
        font.draw(batch, "비교 결과", 30, 152, 260, Align.center, false);
        Map<String, Statistics> r = sim.results();
        List<String> names = new ArrayList<>(r.keySet());
        List<Statistics> stats = new ArrayList<>(r.values());
        BitmapFont mono = game.fonts().mono();
        List<String> lines = new ArrayList<>();
        lines.add(SimulationReport.pad("지표", 28) + String.format("%10s %10s %10s", names.get(0), names.get(1), "차이"));
        for (SimulationReport.Metric m : SimulationReport.METRICS) {
            double a = m.value(stats.get(0)), b = m.value(stats.get(1));
            lines.add(SimulationReport.pad(m.label(), 28) + String.format("%10.2f %10.2f %+10.2f", a, b, b - a));
        }
        for (int i = 0; i < lines.size(); i++)
            small(batch, mono, lines.get(i), 38, 136 - i * 7, 0, Align.left, i == 0 ? LABEL : Color.WHITE);
        csv.draw(batch, game.art(), font);
        close.draw(batch, game.art(), font);
        small(batch, font, status.isEmpty() ? "같은 도착 비행기 · 시뮬레이션 시간 1~" + sim.steps() : status,
                34, 61, 252, Align.center, status.isEmpty() ? LABEL : statusColor);
    }
}
