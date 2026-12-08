package pixeltower.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.render.BalanceLoader;
import pixeltower.render.NineButton;
import pixeltower.render.Pointer;
import pixeltower.render.WorldLayout;
import pixeltower.tower.*;

import java.util.*;

/**
 * 게임 모드 플레이 화면 (요청서 v2 §3). 맵은 최종 등급 크기 + 바깥 여백이라 어느 배율에서든 빈 곳 드래그·방향키로 움직인다.
 * 처음 화면은 지은 활주로 위주, 최대 축소는 활주로 자리 전부. 비행기를 클릭하면 빈 활주로로 보낸다. 대기열 UI는 없다.
 * 상점·능력치·Day 완료·강등은 이 화면 위의 오버레이 (열면 일시정지).
 */
public class TowerScreen extends BaseScreen {
    static final Color TEXT = new Color(0.92f, 0.94f, 1f, 1f), DIM = new Color(0.6f, 0.64f, 0.75f, 1f),
            GOLD = new Color(1f, 0.84f, 0.3f, 1f), REP = new Color(0.55f, 0.85f, 1f, 1f),
            BAD = new Color(1f, 0.45f, 0.4f, 1f), GOOD = new Color(0.5f, 1f, 0.55f, 1f),
            FAST = new Color(0.35f, 0.95f, 1f, 0.9f);
    static final float PAN_SPEED = 140, DRAG_START = 3;

    final Balance b;
    final Career career;
    Tower tower;
    WorldLayout layout;
    private final OrthographicCamera worldCam = new OrthographicCamera();
    private final Map<String, TextureRegion> regions = new HashMap<>();
    float camX, camY, time;
    /** 확대·축소: 1 = 기본, 클수록 넓게 본다 (휠, +/− 키) */
    float zoom = 1;
    static final float ZOOM_MIN = 0.5f;
    int hover = -1;
    private boolean pressing, dragging;
    private float pressX, pressY, pressCamX, pressCamY;
    private float shakeTime, shakeAmp, hitStop, flash;
    private final List<Popup> popups = new ArrayList<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private final List<Toast> toasts = new ArrayList<>();
    private final Map<Integer, float[]> lastPose = new HashMap<>();
    /** 스크린샷 검증용: 상태를 멈춘다 */
    boolean frozen;
    Overlay overlay;

    record Popup(String text, float x, float y, Color color, float born, boolean big) {}
    record Ghost(PlaneType type, float x, float y, float heading, float born, int kind) {}
    record Toast(String text, Color color, float born) {}

    /** 화면 위 창: 열려 있으면 엔진이 멈춘다 */
    interface Overlay {
        /** true면 닫는다 */
        boolean update(float delta, Pointer p);
        void draw(SpriteBatch batch);
    }

    public TowerScreen(PixelTowerGame game, Career career) {
        this(game, career, BalanceLoader.load());
    }

    TowerScreen(PixelTowerGame game, Career career, Balance balance) {
        super(game);
        this.b = balance;
        this.career = career;
        newTower();
        centerOnRunways();
    }

    void newTower() {
        tower = new Tower(b, career, career.seed + career.day * 7919L);
        layout = newLayout();
    }

    /** 맵 크기는 최종 등급의 활주로 수로 고정, 지금 활주로 수만 바뀐다 */
    WorldLayout newLayout() {
        return new WorldLayout(career.runways.size(), b.tierRunways[b.tierRunways.length - 1]);
    }

    /** 공항 구조(활주로 수)가 바뀌면 배치를 다시 만든다 */
    void rebuildLayout() {
        tower.refresh();
        layout = newLayout();
        fitAll();
    }

    private void centerOnRunways() { fitAll(); }

    /** 공항 전체를 한눈에 (기본 화면). 활주로가 늘면 자동으로 더 멀리서 본다 */
    void fitAll() {
        float[] v = layout.fitView();
        zoom = v[0];
        camX = v[1];
        camY = v[2];
    }

    /** 최대 축소 = 활주로 자리(최종 등급) 전부가 보이는 화면. 맵이 더 커서 이때도 드래그된다 */
    float zoomMax() { return layout.fullView()[0]; }

    /** 화면 점(px, py)을 고정한 채로 확대·축소 */
    void zoomAt(float factor, float px, float py) {
        float wx = toWorldX(px), wy = toWorldY(py);
        zoom = Math.max(ZOOM_MIN, Math.min(zoomMax(), zoom * factor));
        camX = wx - px * zoom;
        camY = wy - py * zoom;
        clampCam();
    }

    float toWorldX(float px) { return camX + px * zoom; }
    float toWorldY(float py) { return camY + py * zoom; }
    float toScreenX(float wx) { return (wx - camX) / zoom; }
    float toScreenY(float wy) { return (wy - camY) / zoom; }

    void clampCam() {
        zoom = Math.max(ZOOM_MIN, Math.min(zoomMax(), zoom));
        float[] c = layout.clampCamera(camX, camY, zoom);
        camX = c[0];
        camY = c[1];
    }

    // ================================================================ 갱신

    @Override
    protected void update(float delta, Pointer p) {
        time += delta;
        if (overlay != null) {
            if (overlay.update(delta, p)) { Overlay o = overlay; overlay = null; onOverlayClosed(o); }
            return;
        }
        if (hud(delta, p)) return;
        input(delta, p);
        if (frozen) return;
        if (hitStop > 0) { hitStop -= delta; return; }
        tower.update(Math.min(delta, 0.1f));
        events();
        if (tower.planes().stream().anyMatch(Plane::emergency)) game.sfx().loop("siren");
        else game.sfx().stop("siren");
    }

    final NineButton nextDay = new NineButton("다음 날로 →", NineButton.Style.GREEN, 122, 1, 76, 14);
    final NineButton shop = new NineButton("상점", NineButton.Style.BLUE, 3, 1, 40, 14);
    final NineButton skills = new NineButton("능력치", NineButton.Style.BLUE, 46, 1, 46, 14);
    /** 확대·축소 버튼: 노트북 터치패드처럼 휠이 없거나 잘 안 먹을 때 */
    final NineButton zoomIn = new NineButton("+", NineButton.Style.BLUE, 297, 44, 16, 13);
    final NineButton zoomOut = new NineButton("-", NineButton.Style.BLUE, 297, 29, 16, 13);
    static final float MASS_X = 304, MASS_Y = 14, MASS_R = 11;

    /** HUD 버튼. 입력을 먹었으면 true */
    boolean hud(float delta, Pointer p) {
        nextDay.enabled = career.canAdvance(b);
        if (nextDay.update(p) || (nextDay.enabled && p.keys().contains(Input.Keys.ENTER))) { advanceDay(); return true; }
        if (shop.update(p) || p.keys().contains(Input.Keys.Q)) { openUpgrades(0); return true; }
        if (skills.update(p) || p.keys().contains(Input.Keys.E)) { openUpgrades(1); return true; }
        boolean onMass = Math.hypot(p.x() - MASS_X, p.y() - MASS_Y) <= MASS_R + 1;
        if ((onMass && p.justReleased()) || p.keys().contains(Input.Keys.SPACE)) { mass(); return true; }
        if (onMass && (p.justPressed() || p.down())) return true;
        zoomIn.enabled = zoom > ZOOM_MIN + 1e-4f;
        zoomOut.enabled = zoom < zoomMax() - 1e-4f;
        if (zoomIn.update(p)) { zoomAt(1 / 1.25f, 160, 90); game.sfx().play("click"); return true; }
        if (zoomOut.update(p)) { zoomAt(1.25f, 160, 90); game.sfx().play("click"); return true; }
        if ((zoomIn.contains(p.x(), p.y()) || zoomOut.contains(p.x(), p.y())) && (p.justPressed() || p.justReleased())) return true;
        return p.y() < 16 && (p.justPressed() || p.justReleased());
    }

    void openUpgrades(int tab) {
        game.sfx().stop("siren");
        game.sfx().play("click");
        overlay = new UpgradeOverlay(this, tab);
    }

    void mass() {
        if (frozen) return;
        int n = tower.massClearance();
        if (n < 0) {
            game.sfx().play("buzz");
            if (tower.stats().massLevel == 0) toast("일괄 관제는 능력치 #11에서 배운다", DIM);
            else if (career.massUsed >= tower.massUsesPerDay()) toast("오늘 일괄 관제를 다 썼다", BAD);
            return;
        }
        game.sfx().play("sweep");
        game.sfx().play("fanfare");
        shake(0.3f, 2);
    }

    void onOverlayClosed(Overlay o) {
        if (o instanceof UpgradeOverlay u) {
            rebuildLayout();
            save();
            if (u.promoted) {
                game.sfx().play("stamp");
                overlay = new TierUpOverlay(this, career.tier);
            }
        }
    }

    private void input(float delta, Pointer p) {
        float dx = 0, dy = 0;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) dx -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) dx += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) dy -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) dy += 1;
        camX += dx * PAN_SPEED * delta * zoom;
        camY += dy * PAN_SPEED * delta * zoom;
        clampCam();
        if (p.scroll() != 0) zoomAt((float) Math.pow(1.15, p.scroll()), p.x(), p.y());
        if (p.keys().contains(Input.Keys.EQUALS) || p.keys().contains(Input.Keys.PLUS)) zoomAt(1 / 1.25f, 160, 90);
        if (p.keys().contains(Input.Keys.MINUS)) zoomAt(1.25f, 160, 90);

        if (p.keys().contains(Input.Keys.ESCAPE)) escape();

        float wx = toWorldX(p.x()), wy = toWorldY(p.y());
        Plane h = planeAt(wx, wy);
        hover = h == null ? -1 : h.id();

        if (p.justPressed()) {
            pressing = true; dragging = false;
            pressX = p.x(); pressY = p.y(); pressCamX = camX; pressCamY = camY;
        }
        if (pressing && p.down()) {
            float mx = p.x() - pressX, my = p.y() - pressY;
            if (!dragging && Math.hypot(mx, my) > DRAG_START && planeAt(pressCamX + pressX * zoom, pressCamY + pressY * zoom) == null) dragging = true;
            if (dragging) { camX = pressCamX - mx * zoom; camY = pressCamY - my * zoom; clampCam(); }
        }
        if (p.justReleased() && pressing) {
            pressing = false;
            if (!dragging) click(wx, wy);
            dragging = false;
        }
    }

    /** Esc (선택 없음): 저장하고 메뉴로 (하늘의 비행기는 저장하지 않는다) */
    void escape() {
        game.sfx().stop("siren");
        save();
        game.go(new MainMenuScreen(game));
    }

    Plane planeAt(float wx, float wy) {
        Plane best = null;
        double bestD = 1e9;
        for (Plane pl : tower.planes()) {
            if (!pl.waiting()) continue;
            float[] ps = pose(pl);
            double d = Math.hypot(ps[0] - wx, ps[1] - wy);
            if (d <= pl.type().radius() + 2 && d < bestD) { best = pl; bestD = d; }
        }
        return best;
    }

    /** 비행기를 클릭하면 엔진이 고른 빈 활주로로 바로 보낸다. 비행기가 아니면 화재·잔해 클릭 */
    private void click(float wx, float wy) {
        Plane pl = planeAt(wx, wy);
        if (pl != null) { send(pl); return; }
        clickIncident(wx, wy);
    }

    private void send(Plane pl) {
        AssignResult res = tower.autoAssign(pl.id());
        switch (res) {
            case OK -> {
                game.sfx().play(pl.isLanding() ? "land" : "takeoff", 1.2f);
                sentRunway = pl.runway();
                sentTime = time;
            }
            case NO_RUNWAY -> {
                game.sfx().play("buzz");
                busyTime = time;
                toast(pl.isLanding() && !pl.emergency() ? "빈 겸용 활주로가 없다 (착륙기는 이륙 전용에 못 내린다)" : "빈 활주로가 없다", BAD);
            }
            default -> game.sfx().play("buzz");
        }
    }

    /** 방금 보낸 활주로 (초록 반짝), 빈 활주로가 없다고 거절한 순간 (사용 중 활주로 빨강 반짝) */
    private int sentRunway = -1;
    private float sentTime = -9, busyTime = -9;

    void events() {
        for (TowerEvent e : tower.drainEvents()) {
            float[] at = e.planeId() >= 0 ? lastPose.getOrDefault(e.planeId(), new float[]{200, 100, 0, 0}) : new float[]{200, 100, 0, 0};
            switch (e.kind()) {
                case HANDLED, RESCUED -> {
                    float x = at[0], y = at[1] + 8;
                    for (Popup q : popups) if (q.color() == GOLD && time - q.born() < 0.4f && Math.abs(q.x() - x) < 30 && Math.abs(q.y() - y) < 10) y += 9;
                    boolean rescue = e.kind() == TowerEvent.Kind.RESCUED;
                    popups.add(new Popup("+" + e.gold(), x, y, GOLD, time, rescue || e.perfect()));
                    if (e.rep() != 0) popups.add(new Popup((e.rep() > 0 ? "+" : "") + e.rep() + "평판", x + 26, y, REP, time + 0.1f, false));
                    if (e.perfect()) { popups.add(new Popup("PERFECT", x, y + 16, GOOD, time, true)); game.sfx().play("perfect"); hitStop = 0.04f; }
                    if (rescue) { game.sfx().play("land"); shake(0.15f, 1); }
                    game.sfx().play("coin", 1 + 0.03f * Math.min(e.combo(), 20));
                    if (e.runway() < 0) ghosts.add(new Ghost(typeOf(e.planeId()), at[0], at[1], at[2], time, 2));
                }
                case DIVERTED -> {
                    ghosts.add(new Ghost(typeOf(e.planeId()), at[0], at[1], at[2], time, 0));
                    toast(Callsigns.of(e.planeId()) + " 연료 소진 → 회항" + repText(e.rep()), BAD);
                    game.sfx().play("combo_break");
                    shake(0.25f, 2);
                }
                case CANCELLED -> {
                    ghosts.add(new Ghost(typeOf(e.planeId()), at[0], at[1], at[2], time, 1));
                    toast(Callsigns.of(e.planeId()) + " 대기 초과 → 결항" + repText(e.rep()), BAD);
                    game.sfx().play("combo_break");
                }
                case MISTAKE -> toast("조작 실수! 사용 중인 활주로 → 복행" + repText(e.rep()), BAD);
                case EMERGENCY -> {
                    toast("Mayday! " + Callsigns.of(e.planeId()) + " " + (e.text().isEmpty() ? "연료 부족" : e.text()), BAD);
                    game.sfx().play("alert");
                }
                case INSURED -> toast("안전 보험: 평판 감소를 막았다", GOOD);
                case HUSHED -> toast("언론 통제: 사고가 기사로 나가지 않았다 (무사고 유지)", GOOD);
                case SCRUTINY -> {
                    banner("외신 보도! " + (int) b.scrutinyTime + "초간 소티량·골드 감소");
                    game.sfx().play("alert");
                }
                case DEMOTED -> onDemoted(e.text());
                case MASS_CLEARANCE -> onMass(e);
                default -> onOtherEvent(e);
            }
        }
        for (Plane pl : tower.planes()) lastPose.put(pl.id(), pose(pl));
        lastPose.keySet().removeIf(id -> tower.plane(id) == null);
    }

    private final Map<Integer, PlaneType> types = new HashMap<>();

    private PlaneType typeOf(int id) { return types.getOrDefault(id, PlaneType.SMALL); }

    void onDemoted(String text) {
        rebuildLayout();
        toast("강등: " + text.split("\\|")[0], BAD);
    }

    void onMass(TowerEvent e) { flash = 1; }

    void onOtherEvent(TowerEvent e) {
        switch (e.kind()) {
            case FIRE -> { toast("R" + (e.runway() + 1) + " 엔진 화재! 활주로를 클릭해 소방차 출동", BAD); game.sfx().play("explosion"); shake(0.3f, 2); }
            case TRUCK -> game.sfx().play("truck");
            case DEBRIS -> {
                if (e.text().equals("clear")) {
                    float[] d = debrisPos(e.runway(), 0);
                    popups.add(new Popup("+" + e.gold(), d[0] + 6, d[1] + 10, GOLD, time, false));
                } else toast("R" + (e.runway() + 1) + " 조류 충돌 잔해! 클릭해서 치우기", BAD);
            }
            case EVENT_START -> {
                banner = e.text();
                bannerTime = time;
                game.sfx().play("radio");
            }
            case VIP_LATE -> toast("VIP기가 너무 오래 기다린다 (보너스 없음)", BAD);
            default -> { }
        }
    }

    private String banner = "";

    private void banner(String text) { banner = text; bannerTime = time; }
    private float bannerTime = -9;

    static String repText(int rep) { return rep == 0 ? "" : " 평판 " + rep; }

    void toast(String text, Color c) {
        toasts.add(new Toast(text, c, time));
        if (toasts.size() > 4) toasts.remove(0);
    }

    void shake(float t, float amp) { shakeTime = Math.max(shakeTime, t); shakeAmp = Math.max(shakeAmp, amp); }

    float[] pose(Plane pl) {
        types.put(pl.id(), pl.type());
        return layout.pose(pl, time);
    }

    // ================================================================ 그리기

    @Override
    protected void draw(SpriteBatch batch) {
        float sx = 0, sy = 0;
        if (shakeTime > 0) {
            shakeTime -= Gdx.graphics.getDeltaTime();
            sx = (float) Math.round((Math.random() * 2 - 1) * shakeAmp);
            sy = (float) Math.round((Math.random() * 2 - 1) * shakeAmp);
            if (shakeTime <= 0) shakeAmp = 0;
        }
        worldCam.setToOrtho(false, WorldLayout.VIEW_W, WorldLayout.VIEW_H);
        worldCam.zoom = zoom;
        float px = zoom == 1 ? Math.round(camX) : camX, py = zoom == 1 ? Math.round(camY) : camY;
        worldCam.position.set(px + WorldLayout.VIEW_W * zoom / 2 + sx, py + WorldLayout.VIEW_H * zoom / 2 + sy, 0);
        worldCam.update();
        batch.setProjectionMatrix(worldCam.combined);
        drawWorld(batch);
        batch.setProjectionMatrix(game.viewport().getCamera().combined);
        drawWorldLabels(batch);
        drawHud(batch);
        if (overlay != null) overlay.draw(batch);
    }

    private TextureRegion region(String path) {
        return regions.computeIfAbsent(path, k -> new TextureRegion(game.art().tex(k)));
    }

    private void drawWorld(SpriteBatch batch) {
        boolean night = career.night(b);
        Texture grass = game.art().tex(night ? "top/grass_night.png" : "top/grass_day.png");
        // 공항 밖(전체 화면에서 남는 가장자리)까지 잔디로 채운다
        float gx0 = (float) Math.floor(Math.min(0, camX) / 32) * 32, gy0 = (float) Math.floor(Math.min(0, camY) / 32) * 32;
        float gx1 = Math.max(layout.width(), camX + WorldLayout.VIEW_W * zoom), gy1 = Math.max(layout.height(), camY + WorldLayout.VIEW_H * zoom);
        for (float x = gx0; x < gx1; x += 32)
            for (float y = gy0; y < gy1; y += 32) batch.draw(grass, x, y);
        // 계류장·유도로
        float apronW = layout.apronWidth();
        rect(batch, 0, 0, apronW, WorldLayout.APRON_H, night ? new Color(0.28f, 0.29f, 0.33f, 1) : new Color(0.55f, 0.56f, 0.6f, 1));
        rect(batch, 0, WorldLayout.APRON_H - 2, apronW, 2, new Color(0.9f, 0.8f, 0.3f, 0.6f));
        for (int c = 0; c < layout.builtColumns(); c++) {
            float top = layout.runwayRect(layout.topOfColumn(c))[1] + WorldLayout.RUNWAY_H;
            rect(batch, layout.taxiX(c), WorldLayout.APRON_H, 7, top - WorldLayout.APRON_H, night ? new Color(0.24f, 0.25f, 0.29f, 1) : new Color(0.38f, 0.39f, 0.43f, 1));
        }
        drawTerminal(batch);
        Plane hov = hover >= 0 ? tower.plane(hover) : null;
        int preview = hov != null && hov.waiting() && hov.state() != Plane.State.INBOUND ? tower.bestRunway(hov) : -1;
        // 아직 안 지은 활주로 자리: 흐린 테두리
        for (int i = layout.runways(); i < layout.capacity(); i++) {
            float[] r = layout.runwayRect(i);
            Color slot = new Color(1, 1, 1, 0.12f);
            rect(batch, r[0], r[1], r[2], 1, slot);
            rect(batch, r[0], r[1] + r[3] - 1, r[2], 1, slot);
            rect(batch, r[0], r[1], 1, r[3], slot);
            rect(batch, r[0] + r[2] - 1, r[1], 1, r[3], slot);
        }
        for (int i = 0; i < layout.runways(); i++) drawRunway(batch, i, i == preview);
        // 홀딩 원
        for (Plane pl : tower.planes())
            if (pl.isLanding() && pl.state() == Plane.State.HOLDING) {
                float[] h = layout.holding(pl.slot());
                batch.draw(game.art().tex("top/ring.png"), h[0] - 13, h[1] - 13);
            }
        drawIncidents(batch);
        for (Ghost g : ghosts) drawGhost(batch, g);
        ghosts.removeIf(g -> time - g.born() > 1.6f);
        // 이륙기(지상) 먼저, 공중의 착륙기는 위에
        List<Plane> order = new ArrayList<>(tower.planes());
        order.sort(Comparator.comparingDouble(pl -> pose(pl)[3]));
        for (Plane pl : order) drawPlane(batch, pl, false, pl.id() == hover);
        if (night) rect(batch, camX - 8, camY - 8, WorldLayout.VIEW_W * zoom + 16, WorldLayout.VIEW_H * zoom + 16, new Color(0.05f, 0.05f, 0.2f, 0.25f));
        drawWeather(batch);
    }

    /** 잔해 k의 월드 위치 */
    float[] debrisPos(int runway, int k) {
        float[] r = layout.runwayRect(runway);
        return new float[]{r[0] + 40 + k * 46, r[1] + 3};
    }

    void drawIncidents(SpriteBatch batch) {
        for (Runway rw : tower.runways()) {
            if (rw.index() >= layout.runways()) continue;
            float[] r = layout.runwayRect(rw.index());
            float cx = r[0] + r[2] / 2;
            if (rw.fire() > 0) {
                for (int k = -1; k <= 1; k++)
                    batch.draw(game.art().tex("effects/fire_" + ((int) (time * 8) + k + 3) % 3 + ".png"), cx - 6 + k * 14, r[1] - 1);
                if (rw.truck()) {
                    batch.draw(game.art().tex("effects/firetruck_" + ((int) (time * 6) % 2) + ".png"), cx - 40, r[1] - 1);
                } else if ((int) (time * 3) % 2 == 0) rect(batch, cx - 20, r[1] - 3, 40, 1, BAD);
            }
            for (int k = 0; k < rw.debris(); k++) {
                float[] d = debrisPos(rw.index(), k);
                batch.draw(game.art().tex("effects/debris_" + (k % 2) + ".png"), d[0], d[1], 12, 10);
            }
            if (rw.wind() > 0)
                for (int k = 0; k < 6; k++) {
                    float x = r[0] + ((time * 90 + k * 37) % r[2]);
                    rect(batch, x, r[1] + 2 + (k % 3) * 3, 10, 1, new Color(0.85f, 0.92f, 1f, 0.8f));
                }
        }
        int vip = tower.incidents().vipId();
        Plane v = vip >= 0 ? tower.plane(vip) : null;
        if (v != null && v.waiting()) {
            float[] ps = pose(v);
            Texture star = game.art().tex("icons/upgrade_star.png");
            batch.draw(star, ps[0] - 5, ps[1] + 9, 10, 10);
        }
    }

    void drawWeather(SpriteBatch batch) { }

    /** 화재(소방차)·잔해 클릭. 처리했으면 true */
    boolean clickIncident(float wx, float wy) {
        for (Runway rw : tower.runways()) {
            if (rw.index() >= layout.runways()) continue;
            for (int k = rw.debris() - 1; k >= 0; k--) {
                float[] d = debrisPos(rw.index(), k);
                if (wx >= d[0] - 3 && wx <= d[0] + 15 && wy >= d[1] - 3 && wy <= d[1] + 13) {
                    tower.clearDebris(rw.index());
                    game.sfx().play("sweep");
                    return true;
                }
            }
            if (rw.fire() > 0 && !rw.truck() && layout.runwayAt(wx, wy) == rw.index()) {
                tower.dispatchTruck(rw.index());
                return true;
            }
        }
        return false;
    }

    private void drawTerminal(SpriteBatch batch) {
        int idx = Math.min(4, (career.terminal + 1) / 2);
        Texture t = game.art().tex("top/terminal_" + idx + ".png");
        batch.draw(t, 6, 4);
        if (career.dutyFree > 0) {
            Texture df = game.art().tex("top/dutyfree.png");
            batch.draw(df, 6 + t.getWidth() + 4, 6);
        }
    }

    private void drawRunway(SpriteBatch batch, int i, boolean preview) {
        float[] r = layout.runwayRect(i);
        Runway rw = i < tower.runways().size() ? tower.runway(i) : null;
        Texture tile = game.art().tex("top/runway.png"), end = game.art().tex("top/runway_end.png");
        for (float x = r[0] + 8; x < r[0] + r[2] - 8; x += 16)
            batch.draw(tile, x, r[1], Math.min(16, r[0] + r[2] - 8 - x), r[3], 0, 0, (int) Math.min(16, r[0] + r[2] - 8 - x), 12, false, false);
        batch.draw(end, r[0], r[1]);
        batch.draw(end, r[0] + r[2] - 8, r[1], 8, 12, 0, 0, 8, 12, true, false);
        if (rw == null) return;
        if (rw.fast()) {                                  // 고속 활주로: 청록 테두리와 화살표
            rect(batch, r[0] + 8, r[1] + 1, r[2] - 16, 1, FAST);
            rect(batch, r[0] + 8, r[1] + r[3] - 2, r[2] - 16, 1, FAST);
            for (float ax = r[0] + 20; ax < r[0] + r[2] - 20; ax += 40) {
                rect(batch, ax, r[1] + r[3] / 2 - 2, 2, 1, FAST);
                rect(batch, ax + 2, r[1] + r[3] / 2 - 1, 2, 2, FAST);
                rect(batch, ax, r[1] + r[3] / 2 + 1, 2, 1, FAST);
            }
        }
        if (rw.staffed()) batch.draw(game.art().tex("top/staff.png"), r[0] + r[2] + 2, r[1] + 2);
        if (rw.locked()) {
            rect(batch, r[0], r[1], r[2], r[3], new Color(0.05f, 0.05f, 0.08f, 0.7f));
            for (int k = 0; k < 6; k++) {
                rect(batch, r[0] + r[2] / 2 - 6 + k * 2, r[1] + 1 + k * 2, 2, 2, BAD);
                rect(batch, r[0] + r[2] / 2 + 4 - k * 2, r[1] + 1 + k * 2, 2, 2, BAD);
            }
            return;
        }
        if (preview) {                                   // 마우스를 올린 비행기가 갈 활주로
            float pulse = 0.2f + 0.12f * (float) Math.sin(time * 8);
            rect(batch, r[0], r[1], r[2], r[3], new Color(0.3f, 1f, 0.4f, pulse));
            rect(batch, r[0], r[1] - 1, r[2], 1, GOOD);
            rect(batch, r[0], r[1] + r[3], r[2], 1, GOOD);
        }
        if (i == sentRunway && time - sentTime < 0.35f) {
            float a = 0.5f * (1 - (time - sentTime) / 0.35f);
            rect(batch, r[0], r[1], r[2], r[3], new Color(0.3f, 1f, 0.4f, a));
        } else if (time - busyTime < 0.4f && rw.busy()) rect(batch, r[0], r[1], r[2], r[3], new Color(1f, 0.25f, 0.2f, 0.4f));
    }

    private void drawPlane(SpriteBatch batch, Plane pl, boolean sel, boolean hov) {
        float[] ps = pose(pl);
        PlaneType t = pl.type();
        boolean blink = pl.emergency() && ((int) (time * 4) % 2 == 0);
        TextureRegion img = region(blink ? t.emergencySprite() : t.sprite());
        float w = img.getRegionWidth(), h = img.getRegionHeight();
        float alt = ps[3], scale = 1 + 0.25f * alt;
        float x = Math.round(ps[0]), y = Math.round(ps[1]);
        TextureRegion shadow = region("top/plane_" + t.name().toLowerCase() + "_shadow.png");
        float so = 1 + alt * 4;
        batch.draw(shadow, x - w / 2 + so, y - h / 2 - so, w / 2, h / 2, w, h, 1, 1, ps[2]);
        if (sel || hov) {
            TextureRegion mask = region("top/plane_" + t.name().toLowerCase() + "_mask.png");
            Color old = batch.getColor().cpy();
            batch.setColor(sel ? new Color(1f, 0.95f, 0.3f, 1) : new Color(1, 1, 1, 0.7f));
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                batch.draw(mask, x - w / 2 + d[0], y - h / 2 + d[1], w / 2, h / 2, w, h, scale, scale, ps[2]);
            batch.setColor(old);
        }
        batch.draw(img, x - w / 2, y - h / 2, w / 2, h / 2, w, h, scale, scale, ps[2]);
        if (!pl.waiting()) return;
        // 게이지: 착륙기 = 남은 연료, 이륙기 = 남은 대기 시간
        Stats s = tower.stats();
        float frac, gy = y - h / 2 - 4;
        Color c;
        if (pl.isLanding()) {
            frac = (float) Math.max(0, Math.min(1, pl.fuel() / b.fuelTime));
            c = pl.fuel() <= s.emergencyAt ? BAD : pl.fuel() <= s.emergencyAt * 2 ? GOLD : GOOD;
        } else {
            frac = (float) Math.max(0, 1 - pl.waited() / s.takeoffMaxWait);
            c = frac < 0.25f ? BAD : frac < 0.5f ? GOLD : REP;
        }
        rect(batch, x - 6, gy, 12, 2, new Color(0, 0, 0, 0.6f));
        rect(batch, x - 6, gy, Math.max(1, 12 * frac), 2, c);
        if (pl.emergency()) {
            batch.draw(game.art().tex("top/warn.png"), x - 2, y + h / 2 + 2);
            if ((int) (time * 6) % 2 == 0) rect(batch, x - 1, y - 1, 2, 2, new Color(1, 0.2f, 0.2f, 1));
        }
    }

    private void drawGhost(SpriteBatch batch, Ghost g) {
        float age = time - g.born(), a = Math.max(0, 1 - age / 1.6f);
        TextureRegion img = region(g.type().sprite());
        float w = img.getRegionWidth(), h = img.getRegionHeight();
        float x = g.x(), y = g.y(), scale = 1;
        if (g.kind() == 0) { x += age * 90; y += age * 30; scale = 1.2f; }       // 회항: 날아가 버림
        else if (g.kind() == 2) { y += age * 60; scale = 1 + age; }               // 일괄 관제: 위로 솟구침
        Color old = batch.getColor().cpy();
        batch.setColor(1, 1, 1, a);
        batch.draw(img, x - w / 2, y - h / 2, w / 2, h / 2, w, h, scale, scale, g.kind() == 0 ? 20 : g.heading());
        batch.setColor(old);
    }

    /** 월드 위의 글자 (활주로 번호, 팝업): 640×360 글꼴은 화면 좌표로 그린다 */
    private void drawWorldLabels(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        for (int i = 0; i < layout.runways(); i++) {
            float[] r = layout.runwayRect(i);
            float lx = Math.max(2, toScreenX(r[0]) - 34), ly = toScreenY(r[1] + r[3] / 2) + 3;   // 활주로 가운데 높이
            if (ly < 0 || ly > 190) continue;
            Runway rw = i < tower.runways().size() ? tower.runway(i) : null;
            boolean locked = rw != null && rw.locked(), fast = rw != null && rw.fast();
            String label = "R" + (i + 1) + (locked ? " 폐쇄" : fast ? " 고속" : "");
            small(batch, font, label, lx, ly, 0, Align.left, locked ? BAD : fast ? FAST : TEXT);
        }
        for (Popup pu : popups) {
            float age = time - pu.born();
            if (age < 0) continue;
            float a = Math.max(0, 1 - age / 1.1f);
            Color c = new Color(pu.color().r, pu.color().g, pu.color().b, a);
            float x = toScreenX(pu.x()), y = toScreenY(pu.y()) + age * 14;
            if (pu.big()) {
                font.setColor(c);
                font.draw(batch, pu.text(), x - 30, y + 6, 60, Align.center, false);
                font.setColor(Color.WHITE);
            } else small(batch, font, pu.text(), x - 30, y, 60, Align.center, c);
        }
        popups.removeIf(pu -> time - pu.born() > 1.1f);
    }

    // ================================================================ HUD

    void drawHud(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        if (tower.incidents().foggy()) {
            Color old = batch.getColor().cpy();
            batch.setColor(1, 1, 1, 0.55f);
            batch.draw(game.art().tex("overlays/fog.png"), 0, 0, 320, 180);
            batch.setColor(old);
        }
        if (time - bannerTime < 2.5f) {
            float a = Math.min(1, (2.5f - (time - bannerTime)) * 2);
            rect(batch, 0, 112, 320, 18, new Color(0.9f, 0.6f, 0.1f, 0.85f * a));
            font.setColor(new Color(0.1f, 0.05f, 0, a));
            font.draw(batch, banner, 0, 126, 320, Align.center, false);
            font.setColor(Color.WHITE);
        }
        float ex = 4;
        for (Incidents.Active ev : tower.incidents().active()) {
            if (ev.kind() == Incidents.Kind.VIP) continue;
            String txt = ev.kind().nameKo() + " " + (int) Math.ceil(ev.left()) + "초";
            small(batch, font, txt, ex, 163, 0, Align.left, GOLD);
            ex += 44;
        }
        if (tower.scrutiny() > 0) {
            small(batch, font, "외신 보도 " + (int) Math.ceil(tower.scrutiny()) + "초", ex, 163, 0, Align.left, BAD);
            ex += 56;
        }
        if (career.cleanStreak > 0)
            small(batch, font, "무사고 " + career.cleanStreak + "일 골드 +" + Math.round((career.cleanGoldMul(b) - 1) * 100) + "%", ex, 163, 0, Align.left, GOOD);
        // 위 막대
        rect(batch, 0, 166, 320, 14, new Color(0.04f, 0.05f, 0.09f, 0.82f));
        int target = career.target(b);
        small(batch, font, "Day " + career.day, 4, 178, 0, Align.left, TEXT);
        float px = 34, pw = 56;
        rect(batch, px, 169, pw, 5, new Color(0.15f, 0.17f, 0.24f, 1));
        rect(batch, px, 169, pw * Math.min(1f, career.dayProcessed / (float) target), 5, career.canAdvance(b) ? GOOD : REP);
        small(batch, font, career.dayProcessed + "/" + target, px, 178, pw, Align.center, TEXT);
        small(batch, font, "골드 " + String.format("%,d", career.gold), 96, 178, 0, Align.left, GOLD);
        float rx = 158, rwid = 70;
        int next = career.maxTier(b) ? b.tierRep[career.tier] : b.tierRep[career.tier + 1];
        rect(batch, rx, 169, rwid, 5, new Color(0.15f, 0.17f, 0.24f, 1));
        rect(batch, rx, 169, rwid * Math.min(1f, career.rep / (float) Math.max(1, next)), 5, REP);
        small(batch, font, "평판 " + String.format("%,d", career.rep) + (career.maxTier(b) ? "" : " / " + String.format("%,d", next)), rx, 178, rwid, Align.center, TEXT);
        small(batch, font, b.tierNames[career.tier], 232, 178, 84, Align.right, GOLD);

        // 콤보
        if (tower.combo() >= 2) {
            float a = (float) Math.min(1, tower.comboLeft() * 3);
            small(batch, font, "COMBO " + tower.combo() + "  ×" + String.format("%.1f", tower.comboMultiplier()), 200, 163, 116, Align.right, new Color(1f, 0.85f, 0.3f, a));
            rect(batch, 260, 154, 56 * (float) tower.comboLeft(), 2, GOLD);
        }
        if (tower.staffCombo() >= 2 && tower.staffComboMultiplier() > 1)
            small(batch, font, "직원 콤보 " + tower.staffCombo() + "  ×" + String.format("%.2f", tower.staffComboMultiplier()), 200, 151, 116, Align.right, REP);
        drawTooltip(batch, font);
        drawOffscreenArrows(batch);
        drawRadar(batch);
        // 알림
        boolean status = !tower.incidents().active().isEmpty() || tower.scrutiny() > 0 || career.cleanStreak > 0;
        float ty = status ? 154 : 160;
        for (int i = toasts.size() - 1; i >= 0; i--) {
            Toast t = toasts.get(i);
            float age = time - t.born();
            if (age > 3.5f) continue;
            float a = Math.min(1, (3.5f - age) * 2);
            rect(batch, 2, ty - 7, NineButton.textWidth(font, t.text()) / 2 + 4, 7, new Color(0, 0, 0, 0.5f * a));
            small(batch, font, t.text(), 4, ty, 0, Align.left, new Color(t.color().r, t.color().g, t.color().b, a));
            ty -= 7;
        }
        toasts.removeIf(t -> time - t.born() > 3.5f);
        drawBottomBar(batch, font);
        if (flash > 0) {
            rect(batch, 0, 0, 320, 180, new Color(1, 1, 1, flash * 0.8f));
            flash = Math.max(0, flash - Gdx.graphics.getDeltaTime() * 2.5f);
        }
    }

    /** 아래 막대: 버튼들 */
    void drawBottomBar(SpriteBatch batch, BitmapFont font) {
        rect(batch, 0, 0, 320, 16, new Color(0.04f, 0.05f, 0.09f, 0.82f));
        nextDay.enabled = career.canAdvance(b);
        nextDay.draw(batch, game.art(), font);
        zoomIn.enabled = zoom > ZOOM_MIN + 1e-4f;
        zoomOut.enabled = zoom < zoomMax() - 1e-4f;
        zoomIn.draw(batch, game.art(), font);
        zoomOut.draw(batch, game.art(), font);
        shop.draw(batch, game.art(), font);
        skills.draw(batch, game.art(), font);
        if (career.sp > 0) {
            rect(batch, skills.x + skills.w - 7, skills.y + 9, 7, 6, BAD);
            small(batch, font, Integer.toString(career.sp), skills.x + skills.w - 7, skills.y + 15, 7, Align.center, Color.WHITE);
        }
        small(batch, font, "Q 상점 · E 능력치 · Space 일괄", 202, 9, 88, Align.left, DIM);
        drawMassButton(batch, font);
        if (!nextDay.enabled) small(batch, font, "목표까지 " + (career.target(b) - career.dayProcessed) + "대", 122, 24, 76, Align.center, DIM);
        else if ((int) (time * 2) % 2 == 0) rect(batch, 122, 15, 76, 1, GOOD);
    }

    /** 일괄 관제 버튼: 원형 쿨다운 (점 24개), 남은 횟수 */
    private void drawMassButton(SpriteBatch batch, BitmapFont font) {
        Stats st = tower.stats();
        boolean learned = st.massLevel > 0, ready = tower.massReady();
        rect(batch, MASS_X - 9, MASS_Y - 9, 18, 18, ready ? new Color(0.9f, 0.75f, 0.2f, 1) : new Color(0.16f, 0.18f, 0.25f, 1));
        rect(batch, MASS_X - 7, MASS_Y - 7, 14, 14, ready ? new Color(1f, 0.92f, 0.5f, 1) : new Color(0.1f, 0.11f, 0.16f, 1));
        batch.draw(game.art().tex("icons/upgrade_expand.png"), MASS_X - 6, MASS_Y - 6, 12, 12);
        double frac = !learned ? 0 : 1 - tower.massCooldown() / tower.massCooldownTotal();
        for (int k = 0; k < 24; k++) {
            double a = Math.PI / 2 - k * Math.PI * 2 / 24;
            boolean lit = k < frac * 24;
            rect(batch, MASS_X + (float) Math.cos(a) * MASS_R - 1, MASS_Y + (float) Math.sin(a) * MASS_R - 1, 2, 2,
                    !learned ? new Color(0.25f, 0.27f, 0.35f, 1) : lit ? (ready ? GOLD : REP) : new Color(0.2f, 0.22f, 0.3f, 1));
        }
        if (learned) small(batch, font, (tower.massUsesPerDay() - career.massUsed) + "/" + tower.massUsesPerDay(), MASS_X - 30, MASS_Y + 17, 24, Align.right, ready ? GOLD : DIM);
        if (ready && (int) (time * 3) % 2 == 0) rect(batch, MASS_X - 10, MASS_Y + 10, 20, 1, GOLD);
    }

    private void drawTooltip(SpriteBatch batch, BitmapFont font) {
        if (hover < 0) return;
        Plane pl = tower.plane(hover);
        if (pl == null) return;
        float[] ps = pose(pl);
        float x = Math.min(250, toScreenX(ps[0]) + 8), y = Math.max(40, toScreenY(ps[1]) + 14);
        String line2 = pl.isLanding()
                ? "연료 " + Math.max(0, (int) Math.ceil(pl.fuel())) + "초" + (pl.fault() != null ? " · " + pl.fault().kind().nameKo() : "")
                  + (tower.incidents().isVip(pl.id()) ? " · VIP" : "")
                : "남은 대기 " + Math.max(0, (int) Math.ceil(tower.stats().takeoffMaxWait - pl.waited())) + "초";
        rect(batch, x, y - 15, 66, 15, new Color(0.04f, 0.05f, 0.09f, 0.85f));
        small(batch, font, pl.callsign() + " " + pl.type().nameKo() + (pl.isLanding() ? " 착륙" : " 이륙"), x + 2, y - 1, 0, Align.left, TEXT);
        small(batch, font, line2, x + 2, y - 8, 0, Align.left, pl.emergency() ? BAD : DIM);
    }

    /** 화면 밖 긴급기 방향 화살표 */
    private void drawOffscreenArrows(SpriteBatch batch) {
        for (Plane pl : tower.planes()) {
            if (!pl.emergency() || !pl.waiting()) continue;
            float[] ps = pose(pl);
            float x = toScreenX(ps[0]), y = toScreenY(ps[1]);
            if (x >= 0 && x <= 320 && y >= 18 && y <= 166) continue;
            float cx = Math.max(4, Math.min(312, x)), cy = Math.max(20, Math.min(158, y));
            if ((int) (time * 4) % 2 == 0) rect(batch, cx, cy, 5, 5, BAD);
            rect(batch, cx + 1, cy + 1, 3, 3, Color.WHITE);
        }
    }

    /** 레이더 능력치: 오른쪽 위 미니맵. 공항 전체가 보일 때는 필요 없으니 확대했을 때만 */
    private void drawRadar(SpriteBatch batch) {
        if (tower.stats().radar <= 0 || zoom >= zoomMax() - 1e-4f) return;
        float s = 0.14f, w = layout.width() * s, h = layout.height() * s, x = 316 - w, y = 150 - h;
        rect(batch, x - 1, y - 1, w + 2, h + 2, new Color(0, 0, 0, 0.7f));
        rect(batch, x, y, w, h, new Color(0.1f, 0.25f, 0.15f, 0.8f));
        for (int i = 0; i < layout.runways(); i++) {
            float[] r = layout.runwayRect(i);
            rect(batch, x + r[0] * s, y + r[1] * s, r[2] * s, Math.max(1, r[3] * s), new Color(0.5f, 0.5f, 0.55f, 1));
        }
        for (Plane pl : tower.planes()) {
            float[] ps = pose(pl);
            rect(batch, x + ps[0] * s, y + ps[1] * s, 1, 1, pl.emergency() ? BAD : Color.WHITE);
        }
        float fx = Math.max(x, x + camX * s), fw = Math.min(x + w, x + (camX + 320 * zoom) * s) - fx;
        rect(batch, fx, Math.max(y, y + camY * s), fw, 1, GOLD);
        rect(batch, fx, Math.min(y + h - 1, y + (camY + 180 * zoom) * s), fw, 1, GOLD);
    }

    @Override
    public void hide() { game.sfx().stop("siren"); }

    // 오버레이가 쓰는 그리기 도우미
    void rectPublic(SpriteBatch batch, float x, float y, float w, float h, Color c) { rect(batch, x, y, w, h, c); }
    void smallPublic(SpriteBatch batch, String text, float x, float yTop, float w, int align, Color c) {
        small(batch, game.fonts().ui(), text, x, yTop, w, align, c);
    }
    BitmapFont font() { return game.fonts().ui(); }
    PixelTowerGame game() { return game; }

    /** 저장 (다음 날·승급·창 닫기). 스크린샷 모드에서도 임시 파일에만 쓴다 */
    void save() {
        try { game.saveStore().save(career); } catch (RuntimeException e) { toast("저장 실패: " + e.getMessage(), BAD); }
    }

    /** 다음 날로: SP·급여·보너스 정산, 저장, Day 완료 연출 */
    void advanceDay() {
        if (!career.canAdvance(b)) return;
        Career.DaySummary sum = career.advanceDay(b, tower.stats());
        save();
        game.sfx().play("fanfare");
        overlay = new DayOverlay(this, sum, (float) b.dayOverlaySeconds);
    }

    // ================================================================ 스크린샷 검증

    /** --screen=play 계열: 시드 1로 잠시 진행한 상태 (멈춤) */
    public static TowerScreen demo(PixelTowerGame game, String name) {
        Career c = Career.start(1);
        if (name.equals("skills")) { c.skills.put(11, 2); c.skills.put(3, 3); }
        if (name.equals("play-incident")) { c.tier = 1; c.rep = 300; c.runways.add(false); c.runways.add(false); }
        if (name.equals("play-big")) {
            c.tier = 4;
            for (int i = 0; i < 10; i++) c.runways.add(i % 3 == 2);
            c.staff = 4;
            c.terminal = 8;
            c.dutyFree = 2;
            c.skills.put(27, 1);
            c.rep = 42000;
            c.gold = 123456;
            c.day = 31;
        }
        if (name.equals("play-big")) c.cleanStreak = 6;
        TowerScreen s = new TowerScreen(game, c, Balance.defaults());
        DemoDriver.warmUp(s, name);
        if (name.equals("play-big")) { s.zoom = s.zoomMax(); s.clampCam(); }
        if (name.equals("play-zoom")) { for (int i = 0; i < 10; i++) s.zoomAt(1.25f, 160, 90); }
        s.frozen = true;
        if (name.equals("day-done")) { c.dayProcessed = Math.max(c.dayProcessed, 21); c.staff = 1; s.advanceDay(); }
        if (name.equals("shop") || name.equals("skills")) { c.gold = 640; c.sp = 5; c.rep = 100; s.overlay = new UpgradeOverlay(s, name.equals("shop") ? 0 : 1); }
        if (name.equals("play-incident")) {
            Tower t = s.tower;
            Plane f = t.spawnLanding(PlaneType.MEDIUM, 40), d = t.spawnLanding(PlaneType.SMALL, 40);
            t.incidents().declare(f, EmergencyKind.ENGINE_FIRE);
            t.incidents().declare(d, EmergencyKind.BIRD_STRIKE);
            t.assign(f.id(), 0);
            t.assign(d.id(), 2);
            for (int i = 0; i < 90; i++) { t.update(0.05); s.time += 0.05f; }
            t.incidents().start(Incidents.Kind.CROSSWIND, 30);
            t.incidents().start(Incidents.Kind.FOG, 30);
            s.events();
        }
        if (name.equals("tierup")) {                     // 새로 열린 것이 가장 많은 등급 (스크롤 확인용)
            int best = 1;
            for (int k = 1; k < s.b.tiers(); k++) if (TierUpOverlay.unlocks(s.b, k).size() > TierUpOverlay.unlocks(s.b, best).size()) best = k;
            s.overlay = new TierUpOverlay(s, best);
        }
        if (name.equals("demoted")) s.overlay = new DemotedOverlay(s, "일반 공항", 2);
        return s;
    }
}
