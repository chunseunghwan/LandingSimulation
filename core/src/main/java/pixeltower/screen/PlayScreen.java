package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.*;
import pixeltower.model.Movement;
import pixeltower.model.Runway;
import pixeltower.render.PixelViewport;
import pixeltower.render.PlaneAnimator;
import pixeltower.render.PlayLayout;
import pixeltower.render.Pointer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 게임 플레이 화면: 위는 관제탑 유리창(활주로·비행기·하늘 줄 긴급 카드), 아래는 콘솔(스트립 보드 + 계기).
 * 조작은 클릭만: 스트립(큐 선두 비행기)이나 긴급 카드를 클릭해 집고 → 활주로를 클릭(또는 숫자키)하면 다음 틱에 처리된다.
 * 손을 놓아도 자동 관제가 몇 틱 뒤에 처리하지만, 직접 처리하면 수당 ×2와 콤보가 붙는다.
 * 매 프레임 TickTimer가 정한 만큼 Shift.step()을 부르고, 그 사이에는 그리기만 한다.
 */
public class PlayScreen extends BaseScreen {
    /** 이동 애니메이션 길이 (초). 틱(0.75초)보다 조금 길게 → 앞뒤 틱의 비행기가 겹쳐 보인다 */
    private static final float ANIM_SECONDS = 1.4f, POP_SECONDS = 1f, PERFECT_SECONDS = 0.9f,
            EXPLOSION_SECONDS = 1.5f, MESSAGE_SECONDS = 1.5f, COMBO_SHAKE = 0.25f;
    private static final int STRIP_LEFT = 7, STRIP_RIGHT = 12;
    private static final Color INK = new Color(0.12f, 0.12f, 0.18f, 1f);
    private static final Color CARD_TEXT = new Color(0.30f, 0.08f, 0.08f, 1f);
    private static final Color COUNT_RED = new Color(0.85f, 0.10f, 0.10f, 1f);
    private static final Color FUEL_OK = new Color(0.15f, 0.30f, 0.65f, 1f);
    private static final Color FUEL_WARN = new Color(0.85f, 0.45f, 0.0f, 1f);
    private static final Color ASSIGNED = new Color(0.05f, 0.45f, 0.15f, 1f);
    private static final Color HUD = new Color(0.80f, 0.90f, 1f, 1f);
    private static final Color DISPLAY = new Color(0.45f, 1f, 0.55f, 1f);
    private static final Color OK_BAND = new Color(0.35f, 1f, 0.45f, 0.20f);
    private static final Color OK_HOVER = new Color(0.45f, 1f, 0.55f, 0.45f);
    private static final Color NO_BAND = new Color(1f, 0.30f, 0.30f, 0.16f);
    private static final Color BAR_AUTO = new Color(0.40f, 0.55f, 0.85f, 1f);
    private static final Color BAR_GOLD = new Color(1f, 0.80f, 0.20f, 1f);
    private static final Color SHADOW = new Color(0, 0, 0, 0.55f);

    private final Shift shift;
    private final TickTimer timer;
    private final float[] runwayY;
    private final List<Anim> anims = new ArrayList<>();
    private final List<Pop> pops = new ArrayList<>();
    private float time, explosionAge = -1, messageAge = MESSAGE_SECONDS, comboAge = COMBO_SHAKE;
    private String message = "";
    private int lastCombo;
    /** 집은 것: 긴급 카드 또는 스트립의 비행기 id, 없으면 null */
    private Selection selected;
    /** 스크린샷 모드: 시간을 멈추고 입력을 받지 않는다 */
    private final boolean frozen;

    private record Selection(int planeId, boolean card) {}
    private record Anim(Movement m, PlaneType type, float[] age) {}
    private record Pop(float x, float y, int amount, boolean manual, boolean perfect, float[] age) {}

    public PlayScreen(PixelTowerGame game, long seed) { this(game, seed, null); }

    /** demo: null(일반), "play"(봇과 60틱 진행), "play-select"(첫 긴급 카드를 집은 상태) */
    public PlayScreen(PixelTowerGame game, long seed, String demo) {
        super(game);
        shift = new Shift(GameRules.base(), seed);
        timer = new TickTimer(shift.rules().tickSeconds());
        runwayY = PlayLayout.runwayYs(shift.airport().runways().size());
        frozen = demo != null;
        if ("play".equals(demo)) {
            DemoBot.run(shift, 59);
            DemoBot.assignAll(shift);
            DemoBot.clearSome(shift, 2);
            stepAndAnimate();
            DemoBot.clearSome(shift, 1);
            freezeAnimations(0.55f);
        } else if ("play-select".equals(demo)) {
            while (shift.cards().isEmpty() && !shift.over()) {
                anims.clear();   // 마지막 틱의 애니메이션만 남긴다
                pops.clear();
                DemoBot.clearSome(shift, 1);
                stepAndAnimate();
            }
            freezeAnimations(0.5f);
            if (!shift.cards().isEmpty()) selected = new Selection(shift.cards().get(0).plane().id(), true);
        }
    }

    private void freezeAnimations(float t) {
        for (Anim a : anims) a.age()[0] = t * ANIM_SECONDS;
        for (Pop p : pops) p.age()[0] = 0.3f;
    }

    public Shift shift() { return shift; }

    // ───────────────────────── 갱신 ─────────────────────────

    @Override
    protected void update(float delta, Pointer p) {
        time += delta;
        if (frozen) return;
        for (int i = 0; i < p.keys().size; i++) {
            int k = p.keys().get(i);
            if (k == Input.Keys.ESCAPE) {
                if (selected != null) selected = null;
                else { game.go(new MainMenuScreen(game)); return; }
            }
            if (k == Input.Keys.SPACE && !shift.over()) timer.setPaused(!timer.paused());
            int r = runwayKey(k);
            if (r >= 0 && selected != null && !shift.over()) assign(r);
        }

        if (shift.gameOver()) {                   // 폭발을 보여 준 뒤 게임 오버 화면
            explosionAge += delta;
            age(delta);
            if (explosionAge >= EXPLOSION_SECONDS) game.go(new GameOverScreen(game, shift));
            return;
        }
        if (shift.finished()) { game.go(new ShiftEndScreen(game, shift)); return; }

        if (p.justPressed()) click(p.x(), p.y());
        if (timer.advance(delta) > 0) {
            stepAndAnimate();
            if (shift.gameOver()) { explosionAge = 0; selected = null; }
        }
        if (selected != null && !stillSelectable(selected)) selected = null;   // 처리됐거나 사라짐
        if (!timer.paused()) age(delta);
        messageAge += delta;
        comboAge += delta;
    }

    /** 숫자키 1~9 → 활주로 인덱스, 아니면 −1 */
    private int runwayKey(int k) {
        int n = -1;
        if (k >= Input.Keys.NUM_1 && k <= Input.Keys.NUM_9) n = k - Input.Keys.NUM_1;
        if (k >= Input.Keys.NUMPAD_1 && k <= Input.Keys.NUMPAD_9) n = k - Input.Keys.NUMPAD_1;
        return n < shift.airport().runways().size() ? n : -1;
    }

    /** 클릭: 카드·스트립 = 집기(같은 것 = 놓기), 집은 상태에서 활주로 = 배정, 그 밖 = 놓기 */
    private void click(float x, float y) {
        int sky = PlayLayout.skyCardAt(x, y, visibleCards().size());
        if (sky >= 0) {
            EmergencyCard c = visibleCards().get(sky);
            if (c.reservedRunway() < 0) toggle(new Selection(c.plane().id(), true));
            return;
        }
        int[] cell = PlayLayout.stripAt(x, y);
        if (cell != null) {
            Strip st = stripAt(cell[0], cell[1]);
            if (st != null && st.reservedRunway() < 0) toggle(new Selection(st.plane().id(), false));
            else if (st == null) selected = null;
            return;
        }
        int r = PlayLayout.runwayAt(x, y, runwayY.length);
        if (r >= 0 && selected != null && !shift.over()) { assign(r); return; }
        selected = null;
    }

    private void toggle(Selection s) { selected = s.equals(selected) ? null : s; }

    private void assign(int r) {
        AssignResult res = selected.card() ? shift.assign(selected.planeId(), r) : shift.clearStrip(selected.planeId(), r);
        if (res == AssignResult.OK) { selected = null; return; }
        say(text(res, r));
        if (res == AssignResult.NO_SUCH_CARD || res == AssignResult.NO_SUCH_PLANE || res == AssignResult.ALREADY_ASSIGNED)
            selected = null;
    }

    private boolean stillSelectable(Selection s) {
        if (s.card()) {
            EmergencyCard c = card(s.planeId());
            return c != null && c.reservedRunway() < 0;
        }
        Strip st = strip(s.planeId());
        return st != null && st.reservedRunway() < 0;
    }

    private static String text(AssignResult res, int r) {
        return switch (res) {
            case RUNWAY_RESERVED -> "R" + (r + 1) + "는 이번 틱에 이미 배정됨";
            case ALREADY_ASSIGNED -> "이미 배정됨";
            case NO_SUCH_CARD -> "이미 처리된 카드";
            case NO_SUCH_RUNWAY -> "활주로가 아님";
            case NO_SUCH_PLANE -> "이미 처리된 비행기";
            case CANNOT_LAND_HERE -> "R" + (r + 1) + "는 이륙 전용";
            case RUNWAY_CLOSED -> "R" + (r + 1) + " 폐쇄 중";
            case HALTED -> "하이재킹 경보: 이착륙 정지";
            case WRONG_RUNWAY -> "기체 결함기는 R1에만";
            case OK -> "";
        };
    }

    private void say(String s) { message = s; messageAge = 0; }

    private void stepAndAnimate() {
        shift.step();
        for (ScoreEvent e : shift.scoreEvents()) {
            Movement m = e.movement();
            anims.add(new Anim(m, PlaneType.of(m.plane().id()), new float[1]));
            if (e.coins() > 0) {
                float[] at = PlaneAnimator.payoutSpot(m.kind(), runwayY[m.runwayIndex()]);
                pops.add(new Pop(at[0], at[1], e.coins(), e.manual() || m.kind() == Movement.Kind.EMERGENCY_LAND,
                        e.perfect(), new float[1]));
            }
        }
        int combo = shift.scoring().combo();
        if (combo > lastCombo) comboAge = 0;
        lastCombo = combo;
    }

    private void age(float delta) {
        for (Iterator<Anim> it = anims.iterator(); it.hasNext(); ) {
            Anim a = it.next();
            if ((a.age()[0] += delta) >= ANIM_SECONDS) it.remove();
        }
        for (Iterator<Pop> it = pops.iterator(); it.hasNext(); ) {
            Pop q = it.next();
            if ((q.age()[0] += delta) >= Math.max(POP_SECONDS, PERFECT_SECONDS)) it.remove();
        }
    }

    private List<EmergencyCard> visibleCards() {
        List<EmergencyCard> all = shift.cards();
        return all.subList(0, Math.min(all.size(), shift.loadout().skyCards));
    }

    private EmergencyCard card(int planeId) {
        for (EmergencyCard c : shift.cards()) if (c.plane().id() == planeId) return c;
        return null;
    }

    private Strip stripAt(int col, int row) {
        StripBoard b = shift.board();
        List<Strip> list = col == 0 ? b.landing() : b.takeoff();
        return row < list.size() ? list.get(row) : null;
    }

    private Strip strip(int planeId) {
        StripBoard b = shift.board();
        for (Strip s : b.landing()) if (s.plane().id() == planeId) return s;
        for (Strip s : b.takeoff()) if (s.plane().id() == planeId) return s;
        return null;
    }

    @Override public boolean readyForScreenshot() { return true; }

    // ───────────────────────── 그리기 ─────────────────────────

    @Override
    protected void draw(SpriteBatch batch) {
        boolean alarm = !shift.cards().isEmpty();
        batch.draw(game.art().tex("backgrounds/tier1_low_day.png"), 0, PlayLayout.WINDOW_Y);
        drawRunwayHints(batch);
        drawCircling(batch);
        for (Anim a : anims) drawAnim(batch, a);
        if (explosionAge >= 0) drawExplosion(batch);
        batch.draw(game.art().tex("ui/window_frame.png"), 0, PlayLayout.WINDOW_Y);
        drawRunwayLabels(batch);
        drawSkyCards(batch);
        batch.draw(game.art().tex("ui/console_panel.png"), 0, 0);
        drawBoard(batch);
        drawHud(batch);
        drawPops(batch);
        drawBigCombo(batch);
        drawBeacon(batch, alarm);
        if (alarm) {
            Color old = batch.getColor().cpy();
            batch.setColor(1, 1, 1, 0.30f + 0.20f * (float) Math.sin(time * 6));
            batch.draw(game.art().tex("overlays/emergency_vignette.png"), 0, 0);
            batch.setColor(old);
        }
        drawMessages(batch);
    }

    /** 집은 상태: 활주로마다 배정 가능(초록)/불가(빨강) 띠, 마우스 아래는 진하게 */
    private void drawRunwayHints(SpriteBatch batch) {
        if (selected == null) return;
        boolean landing = selected.card() || strip(selected.planeId()) != null && strip(selected.planeId()).landing();
        int hover = PlayLayout.runwayAt(game.pointer().x(), game.pointer().y(), runwayY.length);
        List<Runway> rws = shift.airport().runways();
        for (int i = 0; i < runwayY.length; i++) {
            boolean ok = !shift.runwayReserved(i) && (selected.card() || !landing || rws.get(i).canLand());
            Color c = !ok ? NO_BAND : (i == hover ? OK_HOVER : OK_BAND);
            rect(batch, PlayLayout.GLASS_X0, runwayY[i] - 4, PlayLayout.GLASS_X1 - PlayLayout.GLASS_X0, 9, c);
        }
    }

    /** 활주로 번호 (숫자키 안내) */
    private void drawRunwayLabels(SpriteBatch batch) {
        for (int i = 0; i < runwayY.length; i++) {
            rect(batch, 13, runwayY[i] - 3, 11, 7, SHADOW);
            small(batch, game.fonts().ui(), "R" + (i + 1), 13, runwayY[i] + 3.5f, 11, Align.center, Color.WHITE);
        }
    }

    /** 착륙 대기 중인 비행기 몇 대가 하늘에서 선회 */
    private void drawCircling(SpriteBatch batch) {
        int n = Math.min(shift.airport().waitingLandings(), 5);
        Texture t = game.art().tex(PlaneType.SMALL.sprite());
        for (int i = 0; i < n; i++) {
            float x = ((time * 14 + i * 71) % 360) - 20;
            float y = 136 + (i % 3) * 4 + 2 * (float) Math.sin(time * 1.3f + i);
            batch.draw(t, Math.round(x - t.getWidth() / 2f), Math.round(y));
        }
    }

    private void drawAnim(SpriteBatch batch, Anim a) {
        Movement m = a.m();
        float[] pos = PlaneAnimator.position(m.kind(), runwayY[m.runwayIndex()], a.age()[0] / ANIM_SECONDS);
        String path = m.kind() == Movement.Kind.EMERGENCY_LAND ? a.type().emergencySprite() : a.type().sprite();
        Texture t = game.art().tex(path);
        batch.draw(t, Math.round(pos[0] - t.getWidth() / 2f), Math.round(pos[1] - t.getHeight() / 2f));
    }

    private void drawExplosion(SpriteBatch batch) {
        int f = Math.min(3, (int) (explosionAge / (EXPLOSION_SECONDS / 4)));
        Texture t = game.art().tex("effects/explosion_" + f + ".png");
        batch.draw(t, 160 - t.getWidth() / 2f, 140 - t.getHeight() / 2f);
    }

    /** 3분할로 늘린 스트립 바탕 (원본 56×14 → 92×14) */
    private void drawStripBox(SpriteBatch batch, String kind, boolean selectedLook, float x, float y) {
        Texture t = game.art().tex("ui/strip_" + kind + (selectedLook ? "_selected" : "") + ".png");
        int tw = t.getWidth(), th = t.getHeight();
        float w = PlayLayout.STRIP_W, mid = w - STRIP_LEFT - STRIP_RIGHT;
        batch.draw(new TextureRegion(t, 0, 0, STRIP_LEFT, th), x, y, STRIP_LEFT, th);
        batch.draw(new TextureRegion(t, STRIP_LEFT, 0, tw - STRIP_LEFT - STRIP_RIGHT, th), x + STRIP_LEFT, y, mid, th);
        batch.draw(new TextureRegion(t, tw - STRIP_RIGHT, 0, STRIP_RIGHT, th), x + w - STRIP_RIGHT, y, STRIP_RIGHT, th);
    }

    private void drawSkyCards(SpriteBatch batch) {
        List<EmergencyCard> cards = visibleCards();
        for (int i = 0; i < cards.size(); i++) {
            EmergencyCard c = cards.get(i);
            float[] r = PlayLayout.skyCardRect(i);
            boolean sel = selected != null && selected.card() && selected.planeId() == c.plane().id();
            float bob = sel ? 1 : 0;
            drawStripBox(batch, "emergency", sel, r[0], r[1] + bob);
            BitmapFont font = game.fonts().ui();
            small(batch, font, Callsigns.of(c.plane().id()), r[0] + 8, r[1] + bob + 12, 0, Align.left, CARD_TEXT);
            if (c.reservedRunway() >= 0)
                small(batch, font, "→ R" + (c.reservedRunway() + 1), r[0] + 33, r[1] + bob + 12, 0, Align.left, ASSIGNED);
            else
                small(batch, font, c.reason(), r[0] + 33, r[1] + bob + 12, 0, Align.left, CARD_TEXT);
            float frac = Math.min(1f, c.countdown() / (float) shift.rules().declareAt());
            rect(batch, r[0] + 9, r[1] + bob + 2, 38, 2, new Color(0.7f, 0.6f, 0.6f, 1f));
            rect(batch, r[0] + 9, r[1] + bob + 2, 38 * frac, 2, c.countdown() <= 3 ? COUNT_RED : FUEL_WARN);
            boolean blink = c.countdown() <= 3 && (int) (time * 4) % 2 == 1;
            if (!blink) {
                font.setColor(COUNT_RED);
                font.draw(batch, String.valueOf(c.countdown()), r[0] + 40, r[1] + bob + 11, 92 - 40 - STRIP_RIGHT - 2, Align.right, false);
                font.setColor(Color.WHITE);
            }
        }
        int more = shift.cards().size() - cards.size();
        if (more > 0) {
            rect(batch, 290, 140, 26, 8, SHADOW);
            small(batch, game.fonts().ui(), "+" + more + "장", 290, 147, 26, Align.center, Color.SALMON);
        }
    }

    /** 콘솔 스트립 보드: 왼쪽 열 착륙(연료 급한 순), 오른쪽 열 이륙(오래 기다린 순) */
    private void drawBoard(SpriteBatch batch) {
        StripBoard b = shift.board();
        drawColumn(batch, 0, b.landing(), b.moreLanding(), "착륙 대기");
        drawColumn(batch, 1, b.takeoff(), b.moreTakeoff(), "이륙 대기");
    }

    private void drawColumn(SpriteBatch batch, int col, List<Strip> strips, int more, String label) {
        BitmapFont font = game.fonts().ui();
        for (int row = 0; row < strips.size(); row++) {
            float[] r = PlayLayout.stripRect(col, row);
            drawStrip(batch, strips.get(row), r[0], r[1]);
        }
        if (strips.size() < PlayLayout.STRIP_ROWS) {
            float[] r = PlayLayout.stripRect(col, PlayLayout.STRIP_ROWS - 1);
            String s = strips.isEmpty() ? label + " 없음" : label + (more > 0 ? " +" + more : "");
            small(batch, font, s, r[0] + 4, r[1] + 10, 0, Align.left, new Color(0.5f, 0.55f, 0.65f, 1f));
        } else if (more > 0) {
            float[] r = PlayLayout.stripRect(col, PlayLayout.STRIP_ROWS - 1);
            small(batch, font, "+" + more, r[0] + r[2] - 14, r[1] - 0.5f, 0, Align.left, Color.LIGHT_GRAY);
        }
    }

    private void drawStrip(SpriteBatch batch, Strip st, float x, float y) {
        boolean sel = selected != null && !selected.card() && selected.planeId() == st.plane().id();
        boolean reserved = st.reservedRunway() >= 0;
        Color old = batch.getColor().cpy();
        if (st.warn() && !reserved) batch.setColor(1f, 0.93f, 0.6f, 1f);     // 연료 경고: 노란빛
        if (reserved) batch.setColor(0.75f, 0.85f, 0.75f, 1f);
        drawStripBox(batch, st.landing() ? "landing" : "takeoff", sel, x, y + (sel ? 1 : 0));
        batch.setColor(old);
        float yy = y + (sel ? 1 : 0);
        BitmapFont font = game.fonts().ui();
        small(batch, font, Callsigns.of(st.plane().id()), x + 8, yy + 12, 0, Align.left, INK);
        small(batch, font, PlaneType.of(st.plane().id()).nameKo(), x + 33, yy + 12, 0, Align.left,
                new Color(0.4f, 0.42f, 0.5f, 1f));
        if (reserved) {
            small(batch, font, "→ R" + (st.reservedRunway() + 1), x + 56, yy + 12, 0, Align.left, ASSIGNED);
        } else {
            // 자동 관제가 가져가기까지 남은 시간 막대: 금색 = 지금 집으면 PERFECT
            int delay = shift.loadout().autoDelay;
            float left = Math.max(0, Math.min(1, (delay - st.waited()) / (float) delay));
            float bw = st.landing() ? 38 : 60;
            rect(batch, x + 9, yy + 2, bw, 2, new Color(0.6f, 0.6f, 0.65f, 1f));
            rect(batch, x + 9, yy + 2, bw * left, 2, st.waited() < Scoring.PERFECT_WAIT ? BAR_GOLD : BAR_AUTO);
            if (st.landing()) {
                boolean blink = st.warn() && (int) (time * 4) % 2 == 1;
                if (!blink) {
                    font.setColor(st.warn() ? FUEL_WARN : FUEL_OK);
                    font.draw(batch, String.valueOf(st.plane().limitTime()), x + 50, yy + 12, 92 - 50 - STRIP_RIGHT - 1, Align.right, false);
                    font.setColor(Color.WHITE);
                }
            }
        }
    }

    private void drawHud(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        float dx = PlayLayout.DISPLAY_X, dy = PlayLayout.DISPLAY_Y;
        font.setColor(DISPLAY);
        font.draw(batch, shift.clock(), dx + 3, dy + 11);
        font.setColor(Color.WHITE);
        Texture coin = game.art().tex("effects/coin_0.png");
        String coins = String.valueOf(shift.coins());
        batch.draw(coin, dx + PlayLayout.DISPLAY_W - 6 - 8 - 4 * coins.length() - 2, dy + 3);
        small(batch, font, coins, dx, dy + 10, PlayLayout.DISPLAY_W - 4, Align.right, Color.GOLD);

        // 콤보 게이지
        Scoring sc = shift.scoring();
        float x = PlayLayout.PANEL_X + 2;
        Color comboColor = sc.combo() == 0 ? new Color(0.55f, 0.6f, 0.7f, 1f) : Color.GOLD;
        small(batch, font, "콤보 " + sc.combo(), x, 45.5f, 0, Align.left, comboColor);
        small(batch, font, String.format("×%.1f", sc.multiplier()), x, 45.5f, 100, Align.right, comboColor);
        rect(batch, x, 36, 100, 3, new Color(0.15f, 0.16f, 0.2f, 1f));
        rect(batch, x, 36, 100 * sc.comboTimer(), 3, Color.GOLD);

        small(batch, "직접 " + shift.manualCount() + " · 전체 " + (shift.landed() + shift.tookOff())
                + " · PERFECT " + shift.perfectCount(), x, 32, HUD);
        small(batch, "자동 관제: " + shift.airport().policyName(), x, 25.5f, HUD);
        rect(batch, 211, 12, 76, 8, new Color(0.17f, 0.19f, 0.24f, 1f));
        if (selected != null)
            small(batch, "활주로 클릭 / 1~" + runwayY.length + " 키", 212, 19, new Color(1f, 1f, 0.6f, 1f));
        else
            small(batch, "스트립·카드를 클릭", 212, 19, new Color(0.55f, 0.6f, 0.7f, 1f));
    }

    private void drawPops(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        for (Pop q : pops) {
            float age = q.age()[0];
            if (q.perfect() && age < PERFECT_SECONDS) {
                float u = age / PERFECT_SECONDS;
                Texture t = game.art().tex("ui/text_perfect.png");
                Color old = batch.getColor().cpy();
                batch.setColor(1, 1, 1, u < 0.7f ? 1 : 1 - (u - 0.7f) / 0.3f);
                float s = u < 0.15f ? 0.6f + 0.4f * (u / 0.15f) * 1.2f : 1f;
                float w = t.getWidth() * 0.5f * s, h = t.getHeight() * 0.5f * s;
                batch.draw(t, Math.round(q.x() - 30 - w / 2), Math.round(q.y() + 4 + 8 * u), w, h);
                batch.setColor(old);
            }
            if (age >= POP_SECONDS) continue;
            float u = age / POP_SECONDS;
            float y = q.y() + 10 * u;
            if (q.manual()) {
                int f = (int) (age * 8) % 4;
                batch.draw(game.art().tex("effects/coin_" + f + ".png"), Math.round(q.x() - 9), Math.round(y - 1));
                font.setColor(0, 0, 0, 0.7f);
                font.draw(batch, "+" + q.amount(), q.x() + 1, y + 9);
                font.setColor(Color.GOLD);
                font.draw(batch, "+" + q.amount(), q.x(), y + 10);
                font.setColor(Color.WHITE);
            } else {
                small(batch, font, "+" + q.amount(), q.x(), y + 6, 0, Align.left, new Color(0.95f, 0.9f, 0.6f, 0.85f));
            }
        }
    }

    /** 유리창 오른쪽 위: 콤보 2 이상이면 크게, 오를 때 흔들림 */
    private void drawBigCombo(SpriteBatch batch) {
        int combo = shift.scoring().combo();
        if (combo < 2) return;
        float shake = comboAge < COMBO_SHAKE ? (float) Math.sin(comboAge * 80) * 2 * (1 - comboAge / COMBO_SHAKE) : 0;
        Texture t = game.art().tex("ui/text_combo.png");
        float w = t.getWidth() * 0.7f, h = t.getHeight() * 0.7f;
        float x = 238 + shake, y = 130;
        batch.draw(t, x, y, w, h);
        BitmapFont font = game.fonts().ui();
        String n = "×" + combo;
        font.setColor(0, 0, 0, 0.7f);
        font.draw(batch, n, x + w + 3, y + 12);
        font.setColor(combo >= 10 ? Color.ORANGE : Color.GOLD);
        font.draw(batch, n, x + w + 2, y + 13);
        font.setColor(Color.WHITE);
    }

    private void drawBeacon(SpriteBatch batch, boolean alarm) {
        String name = !alarm ? "beacon_off" : ((int) (time / 0.3f) % 2 == 0 ? "beacon_on1" : "beacon_on2");
        Texture t = game.art().tex("ui/" + name + ".png");
        batch.draw(t, (PixelViewport.WIDTH - t.getWidth()) / 2f, PixelViewport.HEIGHT - t.getHeight() - 1);
    }

    private void drawMessages(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        if (timer.paused()) {
            rect(batch, 110, 118, 100, 16, new Color(0, 0, 0, 0.6f));
            font.draw(batch, "일시정지", 110, 130, 100, Align.center, false);
        }
        if (messageAge < MESSAGE_SECONDS) {
            rect(batch, 70, 166, 180, 10, new Color(0, 0, 0, 0.7f));
            small(batch, font, message, 70, 174, 180, Align.center, Color.YELLOW);
        }
    }
}
