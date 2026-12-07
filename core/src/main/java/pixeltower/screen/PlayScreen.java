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
 * 게임 플레이 화면: 위는 관제탑 유리창(활주로·비행기), 아래는 콘솔(긴급 카드 보드 + HUD).
 * 일반 교통은 자동 관제(Baseline)가 처리하고, 플레이어는 긴급 카드를 유리창의 활주로로 끌어다 놓는다.
 * 매 프레임 TickTimer가 정한 만큼 Shift.step()을 부르고, 그 사이에는 그리기만 한다.
 */
public class PlayScreen extends BaseScreen {
    /** 이동 애니메이션 길이 (초). 틱(0.75초)보다 조금 길게 → 앞뒤 틱의 비행기가 겹쳐 보인다 */
    private static final float ANIM_SECONDS = 1.4f, POP_SECONDS = 1f, EXPLOSION_SECONDS = 1.5f, MESSAGE_SECONDS = 1.5f;
    private static final int STRIP_LEFT = 7, STRIP_RIGHT = 12;
    private static final Color CARD_TEXT = new Color(0.30f, 0.08f, 0.08f, 1f);
    private static final Color COUNT_RED = new Color(0.85f, 0.10f, 0.10f, 1f);
    private static final Color ASSIGNED = new Color(0.05f, 0.40f, 0.15f, 1f);
    private static final Color HUD = new Color(0.80f, 0.90f, 1f, 1f);
    private static final Color DISPLAY = new Color(0.45f, 1f, 0.55f, 1f);
    private static final Color HIGHLIGHT = new Color(1f, 1f, 0.55f, 0.35f);

    private final Shift shift;
    private final TickTimer timer;
    private final List<Anim> anims = new ArrayList<>();
    private final List<Pop> pops = new ArrayList<>();
    private float time, explosionAge = -1, messageAge = MESSAGE_SECONDS;
    private String message = "";
    /** 끌고 있는 카드의 비행기 id, 없으면 −1 */
    private int dragId = -1;
    private float dragX, dragY;
    /** 스크린샷 모드: 시간을 멈추고 입력을 받지 않는다 */
    private final boolean frozen;

    private record Anim(Movement m, PlaneType type, float[] age) {}
    private record Pop(float x, float y, int amount, float[] age) {}

    public PlayScreen(PixelTowerGame game, long seed) { this(game, seed, null); }

    /** demo: null(일반), "play"(60틱 진행), "play-drag"(첫 카드를 R3 위로 끌고 있는 상태) */
    public PlayScreen(PixelTowerGame game, long seed, String demo) {
        super(game);
        shift = new Shift(GameRules.base(), seed);
        timer = new TickTimer(shift.rules().tickSeconds());
        frozen = demo != null;
        if ("play".equals(demo)) {
            DemoBot.run(shift, 59);
            stepAndAnimate();
            freezeAnimations(0.55f);
        } else if ("play-drag".equals(demo)) {
            while (shift.cards().isEmpty() && !shift.over()) {
                anims.clear();   // 마지막 틱의 애니메이션만 남긴다
                pops.clear();
                stepAndAnimate();
            }
            freezeAnimations(0.5f);
            if (!shift.cards().isEmpty()) {
                dragId = shift.cards().get(0).plane().id();
                dragX = 160;
                dragY = PlayLayout.RUNWAY_Y[2];
            }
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
            if (k == Input.Keys.ESCAPE) { game.go(new MainMenuScreen(game)); return; }
            if (k == Input.Keys.SPACE && !shift.over()) timer.setPaused(!timer.paused());
        }

        if (shift.gameOver()) {                   // 폭발을 보여 준 뒤 게임 오버 화면
            explosionAge += delta;
            age(delta);
            if (explosionAge >= EXPLOSION_SECONDS) game.go(new GameOverScreen(game, shift));
            return;
        }
        if (shift.finished()) { game.go(new ShiftEndScreen(game, shift)); return; }

        handleDrag(p);
        if (timer.advance(delta) > 0) {
            stepAndAnimate();
            if (shift.gameOver()) { explosionAge = 0; dragId = -1; }
        }
        if (dragId >= 0 && card(dragId) == null) dragId = -1;   // 끌던 카드가 사고로 사라짐
        if (!timer.paused()) age(delta);
        messageAge += delta;
    }

    private void handleDrag(Pointer p) {
        float x = p.x(), y = p.y();
        if (dragId < 0 && p.justPressed()) {
            int slot = PlayLayout.cardAt(x, y, shift.cards().size());
            if (slot >= 0 && shift.cards().get(slot).reservedRunway() < 0) dragId = shift.cards().get(slot).plane().id();
        }
        if (dragId < 0) return;
        dragX = x;
        dragY = y;
        if (p.justReleased() || !p.down()) {
            int r = PlayLayout.runwayAt(x, y);
            if (r >= 0) {
                AssignResult res = shift.assign(dragId, r);
                if (res != AssignResult.OK) say(text(res, r));
            }
            dragId = -1;                          // 놓으면 배정되든 아니든 카드는 보드 칸으로
        }
    }

    private static String text(AssignResult res, int r) {
        return switch (res) {
            case RUNWAY_RESERVED -> "R" + (r + 1) + "는 이번 틱에 이미 배정됨";
            case ALREADY_ASSIGNED -> "이미 배정된 카드";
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
            int coins = e.coins();
            if (coins > 0) {
                float[] at = PlaneAnimator.payoutSpot(m.kind(), m.runwayIndex());
                pops.add(new Pop(at[0], at[1], coins, new float[1]));
            }
        }
    }

    private void age(float delta) {
        for (Iterator<Anim> it = anims.iterator(); it.hasNext(); ) {
            Anim a = it.next();
            if ((a.age()[0] += delta) >= ANIM_SECONDS) it.remove();
        }
        for (Iterator<Pop> it = pops.iterator(); it.hasNext(); ) {
            Pop q = it.next();
            if ((q.age()[0] += delta) >= POP_SECONDS) it.remove();
        }
    }

    private EmergencyCard card(int planeId) {
        for (EmergencyCard c : shift.cards()) if (c.plane().id() == planeId) return c;
        return null;
    }

    @Override public boolean readyForScreenshot() { return true; }

    // ───────────────────────── 그리기 ─────────────────────────

    @Override
    protected void draw(SpriteBatch batch) {
        boolean alarm = !shift.cards().isEmpty();
        batch.draw(game.art().tex("backgrounds/tier1_low_day.png"), 0, PlayLayout.WINDOW_Y);
        drawHighlight(batch);
        drawCircling(batch);
        for (Anim a : anims) drawAnim(batch, a);
        if (explosionAge >= 0) drawExplosion(batch);
        batch.draw(game.art().tex("ui/window_frame.png"), 0, PlayLayout.WINDOW_Y);
        batch.draw(game.art().tex("ui/console_panel.png"), 0, 0);
        drawPops(batch);
        drawBeacon(batch, alarm);
        drawCards(batch);
        drawHud(batch);
        if (alarm) {
            Color old = batch.getColor().cpy();
            batch.setColor(1, 1, 1, 0.35f + 0.25f * (float) Math.sin(time * 6));
            batch.draw(game.art().tex("overlays/emergency_vignette.png"), 0, 0);
            batch.setColor(old);
        }
        drawDragged(batch);
        drawMessages(batch);
    }

    private void drawHighlight(SpriteBatch batch) {
        if (dragId < 0) return;
        int r = PlayLayout.runwayAt(dragX, dragY);
        if (r < 0) return;
        float ry = PlayLayout.RUNWAY_Y[r];
        rect(batch, PlayLayout.GLASS_X0, ry - 4, PlayLayout.GLASS_X1 - PlayLayout.GLASS_X0, 9, HIGHLIGHT);
    }

    /** 착륙 대기 중인 비행기 몇 대가 하늘에서 선회 */
    private void drawCircling(SpriteBatch batch) {
        int n = Math.min(shift.airport().waitingLandings(), 4);
        Texture t = game.art().tex(PlaneType.SMALL.sprite());
        for (int i = 0; i < n; i++) {
            float x = ((time * 14 + i * 87) % 360) - 20;
            float y = 146 + i * 5 + 3 * (float) Math.sin(time * 1.3f + i);
            batch.draw(t, Math.round(x - t.getWidth() / 2f), Math.round(y));
        }
    }

    private void drawAnim(SpriteBatch batch, Anim a) {
        Movement m = a.m();
        float[] pos = PlaneAnimator.position(m.kind(), m.runwayIndex(), a.age()[0] / ANIM_SECONDS);
        String path = m.kind() == Movement.Kind.EMERGENCY_LAND ? a.type().emergencySprite() : a.type().sprite();
        Texture t = game.art().tex(path);
        batch.draw(t, Math.round(pos[0] - t.getWidth() / 2f), Math.round(pos[1] - t.getHeight() / 2f));
    }

    private void drawExplosion(SpriteBatch batch) {
        int f = Math.min(3, (int) (explosionAge / (EXPLOSION_SECONDS / 4)));
        Texture t = game.art().tex("effects/explosion_" + f + ".png");
        batch.draw(t, 160 - t.getWidth() / 2f, 140 - t.getHeight() / 2f);
    }

    private void drawPops(SpriteBatch batch) {
        for (Pop q : pops) {
            float u = q.age()[0] / POP_SECONDS;
            int f = (int) (q.age()[0] * 8) % 4;
            float y = q.y() + 10 * u;
            batch.draw(game.art().tex("effects/coin_" + f + ".png"), Math.round(q.x() - 8), Math.round(y));
            small(batch, game.fonts().ui(), "+" + q.amount(), q.x() + 1, y + 7, 0, Align.left, Color.GOLD);
        }
    }

    private void drawBeacon(SpriteBatch batch, boolean alarm) {
        String name = !alarm ? "beacon_off" : ((int) (time / 0.3f) % 2 == 0 ? "beacon_on1" : "beacon_on2");
        Texture t = game.art().tex("ui/" + name + ".png");
        batch.draw(t, (PixelViewport.WIDTH - t.getWidth()) / 2f, PixelViewport.HEIGHT - t.getHeight() - 1);
    }

    private void drawCards(SpriteBatch batch) {
        List<EmergencyCard> cards = shift.cards();
        int slot = 0;
        for (int i = 0; i < cards.size() && slot < PlayLayout.CARD_SLOTS; i++, slot++) {
            EmergencyCard c = cards.get(i);
            if (c.plane().id() == dragId) continue;   // 끌고 있는 카드는 칸을 비워 둔다
            float[] r = PlayLayout.cardRect(slot);
            drawCard(batch, c, r[0], r[1], false);
        }
        if (cards.size() > PlayLayout.CARD_SLOTS)
            small(batch, "+" + (cards.size() - PlayLayout.CARD_SLOTS) + "장 더", 8, 16, Color.SALMON);
    }

    private void drawDragged(SpriteBatch batch) {
        EmergencyCard c = dragId < 0 ? null : card(dragId);
        if (c == null) return;
        drawCard(batch, c, Math.round(dragX - PlayLayout.CARD_W / 2), Math.round(dragY - PlayLayout.CARD_H / 2), true);
    }

    private void drawCard(SpriteBatch batch, EmergencyCard c, float x, float y, boolean selected) {
        Texture t = game.art().tex(selected ? "ui/strip_emergency_selected.png" : "ui/strip_emergency.png");
        int tw = t.getWidth(), th = t.getHeight();
        float w = PlayLayout.CARD_W, mid = w - STRIP_LEFT - STRIP_RIGHT;
        batch.draw(new TextureRegion(t, 0, 0, STRIP_LEFT, th), x, y, STRIP_LEFT, th);
        batch.draw(new TextureRegion(t, STRIP_LEFT, 0, tw - STRIP_LEFT - STRIP_RIGHT, th), x + STRIP_LEFT, y, mid, th);
        batch.draw(new TextureRegion(t, tw - STRIP_RIGHT, 0, STRIP_RIGHT, th), x + w - STRIP_RIGHT, y, STRIP_RIGHT, th);

        BitmapFont font = game.fonts().ui();
        small(batch, font, Callsigns.of(c.plane().id()), x + 8, y + 13, 0, Align.left, CARD_TEXT);
        if (c.reservedRunway() >= 0)
            small(batch, font, "R" + (c.reservedRunway() + 1) + " 배정", x + 8, y + 7, 0, Align.left, ASSIGNED);
        else
            small(batch, font, c.reason(), x + 8, y + 7, 0, Align.left, CARD_TEXT);
        boolean blink = c.countdown() <= 3 && (int) (time * 4) % 2 == 1;
        if (!blink) {
            font.setColor(COUNT_RED);
            font.draw(batch, String.valueOf(c.countdown()), x + 40, y + 11, w - 40 - STRIP_RIGHT - 2, Align.right, false);
            font.setColor(Color.WHITE);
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

        float x = PlayLayout.PANEL_X + 4, top = 46.5f, step = 6.5f;
        small(batch, "처리 " + (shift.landed() + shift.tookOff()) + "대 · 긴급 " + shift.emergenciesHandled(), x, top, HUD);
        small(batch, "알고리즘: Baseline", x, top - step, HUD);
        List<Runway> rws = shift.airport().runways();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < rws.size(); i++) {
            Runway r = rws.get(i);
            String s = "R" + r.number() + (r.canLand() ? " 착" + r.landingSize() : "") + " 이" + r.takeoffQueue().size();
            if (i == 2) {
                small(batch, line.toString().trim(), x, top - 2 * step, HUD);
                line.setLength(0);
            }
            line.append(s).append("  ");
        }
        small(batch, line.toString().trim(), x, top - 3 * step, HUD);
    }

    private void drawMessages(SpriteBatch batch) {
        BitmapFont font = game.fonts().ui();
        if (timer.paused()) {
            rect(batch, 110, 118, 100, 16, new Color(0, 0, 0, 0.6f));
            font.draw(batch, "일시정지", 110, 130, 100, Align.center, false);
        }
        if (messageAge < MESSAGE_SECONDS) {
            rect(batch, 70, 160, 180, 10, new Color(0, 0, 0, 0.6f));
            small(batch, font, message, 70, 168, 180, Align.center, Color.YELLOW);
        }
    }
}
