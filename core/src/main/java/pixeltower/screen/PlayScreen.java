package pixeltower.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.*;
import pixeltower.model.AirPlane;
import pixeltower.model.Movement;
import pixeltower.model.Runway;
import pixeltower.render.NineButton;
import pixeltower.render.PixelViewport;
import pixeltower.render.PlaneAnimator;
import pixeltower.render.PlayLayout;
import pixeltower.render.Pointer;

import java.util.*;

/**
 * 게임 플레이 화면: 위는 관제탑 유리창(활주로·비행기·하늘 줄 긴급 카드), 아래는 콘솔(스트립 보드 + 계기).
 * 조작은 클릭만: 스트립(큐 선두 비행기)이나 긴급 카드를 클릭해 집고 → 활주로를 클릭(또는 숫자키)하면 다음 틱에 처리된다.
 * 손을 놓아도 자동 관제가 몇 틱 뒤에 처리하지만, 직접 처리하면 수당 ×2와 콤보가 붙는다.
 * 불난 활주로 클릭 = 소방차, 잔해 클릭 = 청소, Shift/버튼 = 슬로모션, 오른쪽 버튼(또는 B) 누르는 동안 = 쌍안경.
 * 매 프레임 TickTimer가 정한 만큼 Shift.step()을 부르고, 그 사이에는 그리기만 한다.
 */
public class PlayScreen extends BaseScreen {
    /** 이동 애니메이션 길이 (초). 틱(0.75초)보다 조금 길게 → 앞뒤 틱의 비행기가 겹쳐 보인다 */
    private static final float ANIM_SECONDS = 1.4f, POP_SECONDS = 1f, PERFECT_SECONDS = 0.9f, FLY_SECONDS = 0.9f,
            EXPLOSION_SECONDS = 1.5f, MESSAGE_SECONDS = 1.5f, COMBO_SHAKE = 0.25f, BUBBLE_SECONDS = 2.6f,
            BANNER_SECONDS = 2.2f, BINO_ZOOM = 2f;
    private static final int STRIP_LEFT = 7, STRIP_RIGHT = 12, MAX_CIRCLING = 6;
    private static final Color INK = new Color(0.12f, 0.12f, 0.18f, 1f);
    private static final Color CARD_TEXT = new Color(0.30f, 0.08f, 0.08f, 1f);
    private static final Color COUNT_RED = new Color(0.85f, 0.10f, 0.10f, 1f);
    private static final Color FUEL_OK = new Color(0.15f, 0.30f, 0.65f, 1f);
    private static final Color FUEL_WARN = new Color(0.85f, 0.45f, 0.0f, 1f);
    private static final Color ASSIGNED = new Color(0.05f, 0.45f, 0.15f, 1f);
    private static final Color HUD = new Color(0.80f, 0.90f, 1f, 1f);
    private static final Color DIM = new Color(0.55f, 0.6f, 0.7f, 1f);
    private static final Color DISPLAY = new Color(0.45f, 1f, 0.55f, 1f);
    private static final Color OK_BAND = new Color(0.35f, 1f, 0.45f, 0.20f);
    private static final Color OK_HOVER = new Color(0.45f, 1f, 0.55f, 0.45f);
    private static final Color NO_BAND = new Color(1f, 0.30f, 0.30f, 0.16f);
    private static final Color CLOSED_BAND = new Color(1f, 0.25f, 0.15f, 0.22f);
    private static final Color BAR_AUTO = new Color(0.40f, 0.55f, 0.85f, 1f);
    private static final Color BAR_GOLD = new Color(1f, 0.80f, 0.20f, 1f);
    private static final Color SHADOW = new Color(0, 0, 0, 0.55f);
    private static final Color BUBBLE = new Color(0.96f, 0.96f, 0.90f, 1f);

    private final Shift shift;
    private final Career career;
    private final TickTimer timer;
    private final float[] runwayY;
    private final List<Anim> anims = new ArrayList<>();
    private final List<Pop> pops = new ArrayList<>();
    private final Deque<Bubble> bubbles = new ArrayDeque<>();
    private final List<Banner> banners = new ArrayList<>();
    private final Set<Integer> knownCards = new HashSet<>();
    private final NineButton slowButton = new NineButton("", NineButton.Style.BLUE, 268, 5, 46, 14);
    private float time, explosionAge = -1, messageAge = MESSAGE_SECONDS, comboAge = COMBO_SHAKE;
    private float hitstop, shakeLeft, shakeDur = 1, shakeAmp, slowLeft, coinPulse;
    private int slowUses;
    private String message = "";
    private int lastCombo;
    private boolean binocular;
    /** 집은 것: 긴급 카드 또는 스트립의 비행기 id, 없으면 null */
    private Selection selected;
    /** 스크린샷 모드: 시간을 멈추고 입력을 받지 않는다 */
    private final boolean frozen;

    private record Selection(int planeId, boolean card) {}
    private record Anim(Movement m, PlaneType type, float[] age) {}
    private record Pop(float x, float y, int amount, boolean manual, boolean perfect, float[] age) {}
    private record Bubble(String callsign, String line, String sub, float[] age) {}
    private record Banner(String text, Color color, float[] age) {}

    /** 커리어 근무: 브리핑에서 만든 Shift를 플레이한다 */
    public PlayScreen(PixelTowerGame game, Career career, Shift shift) { this(game, career, shift, null); }

    /** 스크린샷 데모: "play"(봇과 60틱), "play-select"(첫 긴급 카드를 집은 상태), "play-incident"(화재·잔해·무전), "play-bino"(쌍안경) */
    public PlayScreen(PixelTowerGame game, long seed, String demo) {
        this(game, demoCareer(demo), seed, demo);
    }

    private PlayScreen(PixelTowerGame game, Career career, long seed, String demo) {
        this(game, career, new Shift(GameRules.base(), career.loadout(), seed), demo);
    }

    private PlayScreen(PixelTowerGame game, Career career, Shift shift, String demo) {
        super(game);
        this.career = career;
        this.shift = shift;
        Loadout loadout = shift.loadout();
        timer = new TickTimer(shift.rules().tickSeconds());
        runwayY = PlayLayout.runwayYs(shift.airport().runways().size());
        slowUses = loadout.slowmoUses;
        frozen = demo != null;
        if (demo != null) setupDemo(demo);
    }

    private static Career demoCareer(String demo) {
        Career c = new Career(1);
        if ("play-incident".equals(demo) || "play-bino".equals(demo)) c.tier = 3;
        return c;
    }

    private void setupDemo(String demo) {
        switch (demo) {
            case "play" -> {
                DemoBot.run(shift, 59);
                DemoBot.assignAll(shift);
                DemoBot.clearSome(shift, 2);
                stepAndAnimate();
                DemoBot.clearSome(shift, 1);
                freezeAnimations(0.55f);
            }
            case "play-select" -> {
                while (shift.cards().isEmpty() && !shift.over()) {
                    anims.clear();
                    pops.clear();
                    DemoBot.clearSome(shift, 1);
                    stepAndAnimate();
                }
                freezeAnimations(0.5f);
                if (!shift.cards().isEmpty()) selected = new Selection(shift.cards().get(0).plane().id(), true);
            }
            case "play-incident" -> {
                DemoBot.run(shift, 30);
                landForced(EmergencyType.ENGINE_FIRE, 1);
                landForced(EmergencyType.BIRD_STRIKE, 0);
                DemoBot.run(shift, 2);
                while (shift.airport().waitingLandings() == 0) DemoBot.run(shift, 1);
                shift.forceEmergency(EmergencyType.MEDICAL);
                anims.clear();
                pops.clear();
                stepAndAnimate();
                freezeAnimations(0.5f);
                for (Bubble b : bubbles) b.age()[0] = 0.5f;
            }
            case "play-bino" -> {
                DemoBot.run(shift, 40);
                while (shift.airport().waitingLandings() < 3) DemoBot.run(shift, 1);
                shift.forceEmergency(EmergencyType.ENGINE_FIRE);   // 다음 step에 선언될 결함기 → 연기
                binocular = true;
            }
            default -> {}
        }
    }

    /** 데모: type 긴급을 선언시켜 활주로 r에 착륙시킨다 */
    private void landForced(EmergencyType type, int r) {
        while (shift.airport().waitingLandings() == 0) DemoBot.run(shift, 1);
        shift.forceEmergency(type);
        shift.step();
        for (EmergencyCard c : shift.cards()) if (c.type() == type) shift.assign(c.plane().id(), r);
        shift.step();
    }

    private void freezeAnimations(float t) {
        for (Anim a : anims) a.age()[0] = t * ANIM_SECONDS;
        for (Pop p : pops) p.age()[0] = 0.3f;
    }

    public Shift shift() { return shift; }

    @Override
    public void hide() { game.sfx().stop("siren"); }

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
            if (k == Input.Keys.SHIFT_LEFT || k == Input.Keys.SHIFT_RIGHT) startSlowmo();
            int r = runwayKey(k);
            if (r >= 0 && selected != null && !shift.over()) assign(r);
        }
        binocular = !shift.over() && (p.rightDown() || Gdx.input.isKeyPressed(Input.Keys.B));
        shakeLeft = Math.max(0, shakeLeft - delta);
        coinPulse = Math.max(0, coinPulse - delta);

        if (shift.gameOver()) {                   // 폭발을 보여 준 뒤 게임 오버 화면
            explosionAge += delta;
            age(delta);
            if (explosionAge >= EXPLOSION_SECONDS) game.go(new GameOverScreen(game, career, shift));
            return;
        }
        if (shift.finished()) { game.go(new SettlementScreen(game, career, shift)); return; }

        if (slowButton.update(p)) startSlowmo();
        else if (p.justPressed()) {
            if (binocular) binocularClick(p.x(), p.y());
            else click(p.x(), p.y());
        }
        if (slowLeft > 0 && (slowLeft -= delta) <= 0) timer.setScale(1);

        if (hitstop > 0) {                         // 히트스톱: 아주 잠깐 모든 것이 멈춘다
            hitstop -= delta;
        } else {
            if (timer.advance(delta) > 0) {
                stepAndAnimate();
                if (shift.gameOver()) { explosionAge = 0; selected = null; shake(1.0f, 3); game.sfx().stop("siren"); game.sfx().play("explosion"); }
            }
            if (!timer.paused()) age(delta);
        }
        if (selected != null && !stillSelectable(selected)) selected = null;   // 처리됐거나 사라짐
        messageAge += delta;
        comboAge += delta;
    }

    private void startSlowmo() {
        if (slowUses <= 0 || slowLeft > 0 || shift.over()) { game.sfx().play("buzz"); return; }
        game.sfx().play("slowmo");
        slowUses--;
        slowLeft = shift.loadout().slowmoSeconds;
        timer.setScale(3);
        banner("슬로모션", new Color(0.6f, 0.8f, 1f, 1f));
    }

    private void shake(float seconds, float amp) {
        shakeLeft = shakeDur = seconds;
        shakeAmp = amp;
    }

    /** 숫자키 1~9 → 활주로 인덱스, 아니면 −1 */
    private int runwayKey(int k) {
        int n = -1;
        if (k >= Input.Keys.NUM_1 && k <= Input.Keys.NUM_9) n = k - Input.Keys.NUM_1;
        if (k >= Input.Keys.NUMPAD_1 && k <= Input.Keys.NUMPAD_9) n = k - Input.Keys.NUMPAD_1;
        return n < shift.airport().runways().size() ? n : -1;
    }

    /** 클릭: 카드·스트립 = 집기(같은 것 = 놓기), 불·잔해 = 대응, 집은 상태에서 활주로 = 배정, 그 밖 = 놓기 */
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
        if (incidentClick(x, y)) return;
        int r = PlayLayout.runwayAt(x, y, runwayY.length);
        if (r >= 0 && selected != null && !shift.over()) { assign(r); return; }
        selected = null;
    }

    /** 잔해 하나 또는 불난 활주로(소방차 출동)를 눌렀으면 처리하고 true */
    private boolean incidentClick(float x, float y) {
        Incidents inc = shift.incidents();
        for (int r = 0; r < runwayY.length; r++) {
            if (inc.kind(r) == Incidents.Kind.DEBRIS && Math.abs(y - runwayY[r]) <= 6) {
                List<Float> d = inc.debrisX(r);
                for (int i = 0; i < d.size(); i++)
                    if (Math.abs(x - d.get(i)) <= 6) {
                        float dx = d.get(i);
                        shift.clickDebris(r, i);
                        game.sfx().play("sweep");
                        pops.add(new Pop(dx, runwayY[r] + 4, 2, false, false, new float[1]));
                        return true;
                    }
            }
        }
        int r = PlayLayout.runwayAt(x, y, runwayY.length);
        if (r >= 0 && inc.kind(r) == Incidents.Kind.FIRE && !inc.truckDispatched(r)) {
            shift.dispatchTruck(r);
            game.sfx().play("truck");
            say("R" + (r + 1) + " 소방차 출동!");
            return true;
        }
        return false;
    }

    /** 쌍안경으로 본 하늘에서 결함기를 클릭하면 조기 표시 */
    private void binocularClick(float x, float y) {
        float[] f = binoFocus();
        for (Circling c : circling()) {
            float sx = f[0] + BINO_ZOOM * (c.x - f[0]), sy = f[1] + BINO_ZOOM * (c.y - f[1]);
            if (Math.abs(x - sx) <= 18 && Math.abs(y - sy) <= 10 && shift.markEarly(c.plane.id())) {
                say(Callsigns.of(c.plane.id()) + " 이상 징후 표시! (+3틱, 보너스)");
                return;
            }
        }
    }

    private void toggle(Selection s) {
        selected = s.equals(selected) ? null : s;
        game.sfx().play("click");
    }

    private void assign(int r) {
        AssignResult res = selected.card() ? shift.assign(selected.planeId(), r) : shift.clearStrip(selected.planeId(), r);
        if (res == AssignResult.OK) { selected = null; game.sfx().play("click", 1.3f); return; }
        game.sfx().play("buzz");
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

    private void banner(String text, Color c) { banners.add(new Banner(text, c, new float[1])); }

    private void stepAndAnimate() {
        shift.step();
        boolean coin = false, perfect = false, rescue = false;
        for (ScoreEvent e : shift.scoreEvents()) {
            Movement m = e.movement();
            anims.add(new Anim(m, shift.loadout().planeType(m.plane().id()), new float[1]));
            if (e.coins() > 0) {
                float[] at = PlaneAnimator.payoutSpot(m.kind(), runwayY[m.runwayIndex()]);
                pops.add(new Pop(at[0], at[1], e.coins(), e.manual() || m.kind() == Movement.Kind.EMERGENCY_LAND,
                        e.perfect(), new float[1]));
            }
            if (e.perfect()) hitstop = Math.max(hitstop, 0.035f);
            if (m.kind() == Movement.Kind.EMERGENCY_LAND) hitstop = Math.max(hitstop, 0.06f);
            coin |= e.manual();
            perfect |= e.perfect();
            rescue |= m.kind() == Movement.Kind.EMERGENCY_LAND;
        }
        int combo = shift.scoring().combo();
        if (!frozen) {
            // 코인 음 높이는 콤보가 오를수록 올라간다 (연속 획득 쾌감)
            if (coin) game.sfx().play("coin", 1 + 0.03f * Math.min(combo, 20));
            if (perfect) game.sfx().play("perfect");
            if (rescue) game.sfx().play("land");
            if (lastCombo >= 3 && combo == 0) game.sfx().play("combo_break");
        }
        if (combo > lastCombo) comboAge = 0;
        lastCombo = combo;
        // 새 긴급 카드: 무전 말풍선 + 흔들림
        for (EmergencyCard c : shift.cards()) {
            if (!knownCards.add(c.plane().id())) continue;
            String cs = Callsigns.of(c.plane().id());
            bubbles.add(new Bubble(cs, c.type().radio(), c.type().nameKo() + (c.tagged() ? " · 조기 표시됨" : ""), new float[1]));
            shake(0.25f, 2);
            if (!frozen) game.sfx().play("alert");
        }
        if (!frozen && !shift.startedThisStep().isEmpty()) game.sfx().play("radio");
        if (!frozen && !shift.over()) { if (shift.cards().isEmpty()) game.sfx().stop("siren"); else game.sfx().loop("siren"); }
        for (ShiftEvents.Event e : shift.startedThisStep()) {
            switch (e.kind()) {
                case RUSH -> { banner("러시아워!", Color.ORANGE); bubbles.add(new Bubble("APP", "Heavy traffic inbound.", "러시아워: 도착량 증가", new float[1])); }
                case CROSSWIND -> { banner("측풍 R" + (e.runway() + 1), new Color(0.7f, 0.85f, 1f, 1f)); bubbles.add(new Bubble("TWR", "Strong crosswind, runway " + (e.runway() + 1) + " closed.", "측풍: 활주로 폐쇄", new float[1])); }
                case FOG -> { banner("안개", Color.LIGHT_GRAY); bubbles.add(new Bubble("ATIS", "Visibility dropping, fog.", "안개: 자동 관제 느려짐", new float[1])); }
                case VIP -> { banner("VIP 접근", Color.GOLD); bubbles.add(new Bubble("VIP", "Priority flight inbound.", "금색 스트립: 직접 처리 +보너스", new float[1])); }
            }
        }
        while (bubbles.size() > 3) bubbles.pollFirst();
    }

    private void age(float delta) {
        for (Iterator<Anim> it = anims.iterator(); it.hasNext(); ) {
            Anim a = it.next();
            if ((a.age()[0] += delta) >= ANIM_SECONDS) it.remove();
        }
        for (Iterator<Pop> it = pops.iterator(); it.hasNext(); ) {
            Pop q = it.next();
            float before = q.age()[0];
            q.age()[0] += delta;
            if (q.manual() && before < FLY_SECONDS && q.age()[0] >= FLY_SECONDS) coinPulse = 0.2f;   // 코인이 계기에 도착
            if (q.age()[0] >= Math.max(FLY_SECONDS, PERFECT_SECONDS)) it.remove();
        }
        Bubble b = bubbles.peekFirst();
        if (b != null && (b.age()[0] += delta) >= BUBBLE_SECONDS) bubbles.pollFirst();
        for (Iterator<Banner> it = banners.iterator(); it.hasNext(); )
            if ((it.next().age()[0] += delta) >= BANNER_SECONDS) it.remove();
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

    /** 하늘에서 선회하는 대기 착륙기 (결함기 먼저, 최대 6대). 위치는 id로 정해져 매 프레임 같은 자리 */
    private record Circling(AirPlane plane, float x, float y, boolean smoking, boolean tagged) {}

    private List<Circling> circling() {
        List<AirPlane> planes = new ArrayList<>();
        for (Runway r : shift.airport().runways())
            for (ArrayDeque<AirPlane> q : r.landingQueues()) planes.addAll(q);
        Map<Integer, Shift.Fault> faults = shift.faults();
        planes.sort(Comparator.comparing((AirPlane p) -> !faults.containsKey(p.id())).thenComparingInt(AirPlane::id));
        List<Circling> out = new ArrayList<>();
        for (int i = 0; i < Math.min(MAX_CIRCLING, planes.size()); i++) {
            AirPlane p = planes.get(i);
            int h = (p.id() * 7919) & 0xffff;
            float x = ((time * 14 + h % 360) % 360) - 20;
            float y = 134 + (h / 360 % 4) * 3.5f + 2 * (float) Math.sin(time * 1.3f + h);
            Shift.Fault f = faults.get(p.id());
            out.add(new Circling(p, x, y, f != null, f != null && f.tagged()));
        }
        return out;
    }

    @Override public boolean readyForScreenshot() { return true; }

    // ───────────────────────── 그리기 ─────────────────────────

    @Override
    protected void draw(SpriteBatch batch) {
        float sx = 0, sy = 0;
        if (shakeLeft > 0) {                       // 화면 흔들림: 카메라를 잠깐 옮긴다
            float k = shakeAmp * shakeLeft / shakeDur;
            sx = Math.round((float) Math.sin(time * 90) * k);
            sy = Math.round((float) Math.cos(time * 70) * k);
        }
        moveCameras(batch, sx, sy);
        boolean alarm = !shift.cards().isEmpty();
        batch.draw(game.art().tex(background()), 0, PlayLayout.WINDOW_Y);
        drawIncidentBands(batch);
        drawRunwayHints(batch);
        drawCircling(batch);
        for (Anim a : anims) drawAnim(batch, a);
        drawIncidents(batch);
        if (explosionAge >= 0) drawExplosion(batch);
        drawFog(batch);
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
        if (slowLeft > 0) rect(batch, 0, 0, 320, 180, new Color(0.3f, 0.5f, 1f, 0.10f));
        if (binocular) drawBinocular(batch);
        drawBanners(batch);
        drawBubbles(batch);
        drawMessages(batch);
        moveCameras(batch, -sx, -sy);
    }

    private String background() { return Tiers.background(shift.loadout().tier, shift.loadout().night); }

    private void moveCameras(SpriteBatch batch, float dx, float dy) {
        if (dx == 0 && dy == 0) return;
        Camera cam = game.viewport().getCamera();
        cam.position.add(-dx, -dy, 0);
        cam.update();
        Camera hi = game.viewport().hiResCamera();
        hi.position.add(-dx * 2, -dy * 2, 0);
        hi.update();
        batch.setProjectionMatrix(cam.combined);
    }

    /** 폐쇄된 활주로: 붉은 띠 */
    private void drawIncidentBands(SpriteBatch batch) {
        for (int r = 0; r < runwayY.length; r++)
            if (shift.incidents().closed(r))
                rect(batch, PlayLayout.GLASS_X0, runwayY[r] - 4, PlayLayout.GLASS_X1 - PlayLayout.GLASS_X0, 9, CLOSED_BAND);
    }

    /** 화재(불꽃·소방차), 잔해, 측풍 표시 */
    private void drawIncidents(SpriteBatch batch) {
        Incidents inc = shift.incidents();
        BitmapFont font = game.fonts().ui();
        for (int r = 0; r < runwayY.length; r++) {
            float ry = runwayY[r];
            switch (inc.kind(r)) {
                case FIRE -> {
                    Texture fire = game.art().tex("effects/fire_" + ((int) (time * 8) % 3) + ".png");
                    batch.draw(fire, 196, ry - 3);
                    batch.draw(fire, 204, ry - 4);
                    Texture smoke = game.art().tex("effects/smoke_" + ((int) (time * 4) % 3) + ".png");
                    batch.draw(smoke, 199, ry + 9 + (time * 6) % 6);
                    if (inc.truckDispatched(r)) {
                        float u = 1 - inc.remaining(r) / (float) Math.max(1, shift.loadout().truckTicks);
                        float tx = Math.min(176, -26 + (176 + 26) * Math.min(1, u * 1.6f + 0.3f));
                        batch.draw(game.art().tex("effects/firetruck_" + ((int) (time * 6) % 2) + ".png"), Math.round(tx), ry - 5);
                    } else {
                        rect(batch, 150, ry + 5, 44, 8, SHADOW);
                        small(batch, font, "클릭: 소방차", 150, ry + 12, 44, Align.center, Color.ORANGE);
                    }
                }
                case DEBRIS -> {
                    List<Float> d = inc.debrisX(r);
                    for (int i = 0; i < d.size(); i++)
                        batch.draw(game.art().tex("effects/debris_" + (i % 2) + ".png"), Math.round(d.get(i) - 6), ry - 5, 12, 10);
                    {
                        rect(batch, 56, ry + 5, 40, 8, SHADOW);
                        small(batch, font, "잔해 클릭", 56, ry + 12, 40, Align.center, Color.YELLOW);
                    }
                }
                case CROSSWIND -> {
                    for (float x = 30; x < 300; x += 22) {
                        rect(batch, x, ry - 1, 8, 2, new Color(1f, 0.3f, 0.2f, 0.8f));
                    }
                    small(batch, font, "측풍 폐쇄 " + inc.remaining(r), 120, ry + 12, 80, Align.center, new Color(0.8f, 0.9f, 1f, 1f));
                }
                default -> {}
            }
        }
    }

    private void drawFog(SpriteBatch batch) {
        boolean fog = false;
        for (ShiftEvents.Event e : shift.activeEvents()) fog |= e.kind() == ShiftEvents.Kind.FOG;
        if (!fog) return;
        Color old = batch.getColor().cpy();
        batch.setColor(1, 1, 1, 0.55f + 0.1f * (float) Math.sin(time * 0.7f));
        batch.draw(game.art().tex("overlays/fog.png"), (time * 4) % 20 - 10, PlayLayout.WINDOW_Y);
        batch.setColor(old);
    }

    /** 집은 상태: 활주로마다 배정 가능(초록)/불가(빨강) 띠, 마우스 아래는 진하게 */
    private void drawRunwayHints(SpriteBatch batch) {
        if (selected == null) return;
        EmergencyCard c = selected.card() ? card(selected.planeId()) : null;
        Strip st = selected.card() ? null : strip(selected.planeId());
        boolean landing = c != null || st != null && st.landing();
        int hover = PlayLayout.runwayAt(game.pointer().x(), game.pointer().y(), runwayY.length);
        List<Runway> rws = shift.airport().runways();
        for (int i = 0; i < runwayY.length; i++) {
            boolean ok = !shift.runwayReserved(i) && !shift.incidents().closed(i);
            if (c == null) ok &= !shift.halted() && (!landing || rws.get(i).canLand());
            else ok &= c.type() != EmergencyType.MECHANICAL || i == 0;
            Color col = !ok ? NO_BAND : (i == hover ? OK_HOVER : OK_BAND);
            rect(batch, PlayLayout.GLASS_X0, runwayY[i] - 4, PlayLayout.GLASS_X1 - PlayLayout.GLASS_X0, 9, col);
        }
    }

    /** 활주로 번호 (숫자키 안내) */
    private void drawRunwayLabels(SpriteBatch batch) {
        for (int i = 0; i < runwayY.length; i++) {
            rect(batch, 13, runwayY[i] - 3, 11, 7, SHADOW);
            small(batch, game.fonts().ui(), "R" + (i + 1), 13, runwayY[i] + 3.5f, 11, Align.center,
                    shift.incidents().closed(i) ? Color.SALMON : Color.WHITE);
        }
    }

    /** 착륙 대기 중인 비행기들이 하늘에서 선회 (쌍안경으로 보면 결함기는 연기가 난다) */
    private void drawCircling(SpriteBatch batch) {
        Texture t = game.art().tex(PlaneType.SMALL.sprite());
        for (Circling c : circling())
            batch.draw(t, Math.round(c.x - t.getWidth() / 2f), Math.round(c.y));
    }

    private void drawBinocular(SpriteBatch batch) {
        float[] f = binoFocus();
        Texture bg = game.art().tex(background());
        float z = BINO_ZOOM;
        batch.draw(bg, f[0] - z * f[0], f[1] + z * (PlayLayout.WINDOW_Y - f[1]), bg.getWidth() * z, bg.getHeight() * z);
        Texture t = game.art().tex(PlaneType.SMALL.sprite());
        for (Circling c : circling()) {
            float px = f[0] + z * (c.x - f[0]), py = f[1] + z * (c.y - f[1]);
            if (c.smoking) {
                for (int k = 0; k < 4; k++) {
                    Texture s = game.art().tex("effects/smoke_" + ((int) (time * 6 + k) % 3) + ".png");
                    batch.draw(s, px - t.getWidth() - 2 - k * 8, py + 2 + k * 3, 14 + k * 3, 14 + k * 3);
                }
            }
            batch.draw(t, Math.round(px - t.getWidth()), Math.round(py), t.getWidth() * z, t.getHeight() * z);
            if (c.tagged) small(batch, game.fonts().ui(), "!", px + 14, py + 20, 0, Align.left, Color.YELLOW);
        }
        // 렌즈 마스크: 마우스를 따라 움직이고, 바깥은 검게
        Texture mask = game.art().tex("overlays/binocular_mask.png");
        float mx = f[0] - 160, my = f[1] - 95;
        batch.draw(mask, mx, my);
        Color black = Color.BLACK;
        rect(batch, -400, -400, 400 + mx, 1000, black);
        rect(batch, mx + 320, -400, 800, 1000, black);
        rect(batch, mx, my + 180, 320, 600, black);
        rect(batch, mx, -400, 320, 400 + my, black);
        small(batch, game.fonts().ui(), "쌍안경: 연기 나는 비행기를 클릭하면 조기 표시", 0, 10, 320, Align.center, Color.LIGHT_GRAY);
    }

    /** 쌍안경 초점: 마우스 위치를 하늘·활주로 영역 안으로 */
    private float[] binoFocus() {
        float x = frozen ? 160 : game.pointer().x(), y = frozen ? 140 : game.pointer().y();
        return new float[]{Math.max(60, Math.min(260, x)), Math.max(110, Math.min(160, y))};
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
        batch.draw(t, 160 - t.getWidth(), 140 - t.getHeight(), t.getWidth() * 2, t.getHeight() * 2);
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
            float frac = Math.min(1f, c.countdown() / (float) Math.max(shift.rules().declareAt(), c.type().countdown()));
            rect(batch, r[0] + 9, r[1] + bob + 2, 38, 2, new Color(0.7f, 0.6f, 0.6f, 1f));
            rect(batch, r[0] + 9, r[1] + bob + 2, 38 * frac, 2, c.countdown() <= 3 ? COUNT_RED : FUEL_WARN);
            if (c.type() == EmergencyType.MECHANICAL)
                small(batch, font, "R1만", r[0] + 50, r[1] + bob + 6, 0, Align.left, CARD_TEXT);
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
        if (shift.halted() && (int) (time * 3) % 2 == 0) {
            rect(batch, 60, 128, 200, 12, new Color(0.6f, 0, 0, 0.8f));
            small(batch, game.fonts().ui(), "하이재킹 경보 — 일반 이착륙 정지", 60, 137, 200, Align.center, Color.WHITE);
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
        boolean vip = shift.isVip(st.plane().id());
        Color old = batch.getColor().cpy();
        if (st.warn() && !reserved && !vip) batch.setColor(1f, 0.93f, 0.6f, 1f);     // 연료 경고: 노란빛
        if (reserved) batch.setColor(0.75f, 0.85f, 0.75f, 1f);
        drawStripBox(batch, vip ? "vip" : st.landing() ? "landing" : "takeoff", sel, x, y + (sel ? 1 : 0));
        batch.setColor(old);
        float yy = y + (sel ? 1 : 0);
        BitmapFont font = game.fonts().ui();
        small(batch, font, Callsigns.of(st.plane().id()), x + 8, yy + 12, 0, Align.left, INK);
        small(batch, font, vip ? "VIP" : shift.loadout().planeType(st.plane().id()).nameKo(), x + 33, yy + 12, 0, Align.left,
                vip ? new Color(0.6f, 0.4f, 0f, 1f) : new Color(0.4f, 0.42f, 0.5f, 1f));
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
        Texture coin = game.art().tex("effects/coin_" + (coinPulse > 0 ? (int) (time * 20) % 4 : 0) + ".png");
        String coins = String.valueOf(shift.coins());
        batch.draw(coin, dx + PlayLayout.DISPLAY_W - 6 - 8 - 4 * coins.length() - 2, dy + 3 + (coinPulse > 0 ? 1 : 0));
        small(batch, font, coins, dx, dy + 10 + (coinPulse > 0 ? 1 : 0), PlayLayout.DISPLAY_W - 4, Align.right,
                coinPulse > 0 ? Color.WHITE : Color.GOLD);

        // 콤보 게이지
        Scoring sc = shift.scoring();
        float x = PlayLayout.PANEL_X + 2;
        Color comboColor = sc.combo() == 0 ? DIM : Color.GOLD;
        small(batch, font, "콤보 " + sc.combo(), x, 45.5f, 0, Align.left, comboColor);
        small(batch, font, String.format("×%.1f", sc.multiplier()), x, 45.5f, 100, Align.right, comboColor);
        rect(batch, x, 36, 100, 3, new Color(0.15f, 0.16f, 0.2f, 1f));
        rect(batch, x, 36, 100 * sc.comboTimer(), 3, Color.GOLD);

        small(batch, "직접 " + shift.manualCount() + " · 전체 " + (shift.landed() + shift.tookOff())
                + " · PERFECT " + shift.perfectCount(), x, 32, HUD);
        StringBuilder ev = new StringBuilder();
        for (ShiftEvents.Event e : shift.activeEvents()) if (e.kind() != ShiftEvents.Kind.VIP) ev.append(e.kind().nameKo()).append(' ');
        small(batch, ev.length() > 0 ? ev.toString().trim() + " 중" : "자동 관제: " + shift.airport().policyName(), x, 25.5f,
                ev.length() > 0 ? Color.ORANGE : HUD);
        rect(batch, 211, 12, 55, 8, new Color(0.17f, 0.19f, 0.24f, 1f));
        if (selected != null) small(batch, "활주로/1~" + runwayY.length + " 키", 212, 19, new Color(1f, 1f, 0.6f, 1f));
        else small(batch, "클릭해 집기", 212, 19, DIM);

        slowButton.enabled = slowUses > 0 && slowLeft <= 0;
        slowButton.label = slowLeft > 0 ? String.format("%.0f초", slowLeft) : "    ×" + slowUses;
        slowButton.draw(batch, game.art(), font);
        batch.draw(game.art().tex("icons/cmd_slowmo.png"), 274, 6);
    }

    private void drawPops(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        float cx = PlayLayout.DISPLAY_X + PlayLayout.DISPLAY_W - 20, cy = PlayLayout.DISPLAY_Y + 6;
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
            if (q.manual() && age >= 0.45f && age < FLY_SECONDS) {      // 코인이 계기로 빨려 들어간다
                float u = (age - 0.45f) / (FLY_SECONDS - 0.45f);
                float e = u * u;
                float fx = q.x() + (cx - q.x()) * e, fy = q.y() + 10 + (cy - q.y() - 10) * e + 20 * (float) Math.sin(u * Math.PI);
                batch.draw(game.art().tex("effects/coin_" + ((int) (age * 16) % 4) + ".png"), Math.round(fx - 4), Math.round(fy - 4));
            }
            if (age >= POP_SECONDS) continue;
            float u = age / POP_SECONDS;
            float y = q.y() + 10 * u;
            if (q.manual()) {
                if (age < 0.45f) {
                    int f = (int) (age * 8) % 4;
                    batch.draw(game.art().tex("effects/coin_" + f + ".png"), Math.round(q.x() - 9), Math.round(y - 1));
                }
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

    /** 이벤트 배너: 화면 가운데에 크게 튀어나왔다가 사라짐 */
    private void drawBanners(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        float y = 118;
        for (Banner b : banners) {
            float u = b.age()[0] / BANNER_SECONDS;
            float slide = u < 0.12f ? (1 - u / 0.12f) * 40 : (u > 0.85f ? (u - 0.85f) / 0.15f * -40 : 0);
            rect(batch, 0 + slide, y - 2, 320, 16, new Color(0, 0, 0, 0.55f));
            font.setColor(b.color());
            font.draw(batch, b.text(), slide, y + 11, 320, Align.center, false);
            font.setColor(Color.WHITE);
            y -= 18;
        }
    }

    /** 무전 말풍선 (왼쪽 위, 한 번에 하나) */
    private void drawBubbles(SpriteBatch batch) {
        Bubble b = bubbles.peekFirst();
        if (b == null) return;
        float u = b.age()[0];
        float a = u < 0.15f ? u / 0.15f : (u > BUBBLE_SECONDS - 0.3f ? (BUBBLE_SECONDS - u) / 0.3f : 1);
        if (a <= 0) return;
        float x = 170, y = 163, w = 146, h = 15;
        rect(batch, x, y, w, h, new Color(BUBBLE.r, BUBBLE.g, BUBBLE.b, a));
        rect(batch, x + 8, y - 2, 4, 2, new Color(BUBBLE.r, BUBBLE.g, BUBBLE.b, a));
        BitmapFont font = game.fonts().ui();
        small(batch, font, b.callsign() + ": " + b.line(), x + 2, y + 14f, w - 4, Align.left, new Color(0.1f, 0.1f, 0.2f, a));
        small(batch, font, b.sub(), x + 2, y + 7.5f, w - 4, Align.left, new Color(0.7f, 0.1f, 0.1f, a));
    }

    private void drawMessages(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        if (timer.paused()) {
            rect(batch, 110, 118, 100, 16, new Color(0, 0, 0, 0.6f));
            font.draw(batch, "일시정지", 110, 130, 100, Align.center, false);
        }
        if (messageAge < MESSAGE_SECONDS) {
            rect(batch, 80, 74, 160, 10, new Color(0, 0, 0, 0.7f));
            small(batch, font, message, 80, 82, 160, Align.center, Color.YELLOW);
        }
    }
}
