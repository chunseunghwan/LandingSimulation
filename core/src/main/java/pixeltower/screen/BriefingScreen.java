package pixeltower.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import pixeltower.PixelTowerGame;
import pixeltower.game.*;
import pixeltower.render.NineButton;
import pixeltower.render.NineButton.Style;
import pixeltower.render.PixelViewport;
import pixeltower.render.Pointer;

import java.util.ArrayList;
import java.util.List;

/** 브리핑: 등급·근무 번호·예보·교통량을 보여 주고 근무를 시작한다. 시작할 때 저장 */
public class BriefingScreen extends BaseScreen {
    private static final Color TEXT = new Color(0.85f, 0.9f, 1f, 1f), DIM = new Color(0.6f, 0.65f, 0.75f, 1f);
    private static final String[] TIER_FILES = {"low", "general", "domestic", "intl", "hub", "megahub"};
    private final Career career;
    private final Shift shift;
    private final NineButton start = new NineButton("근무 시작", Style.GREEN, 120, 14, 80, 16);
    private final NineButton upgrade = new NineButton("업그레이드", Style.BLUE, 216, 14, 80, 16);
    private final NineButton menu = new NineButton("메뉴", Style.BLUE, 24, 14, 60, 16);
    private float time;

    public BriefingScreen(PixelTowerGame game, Career career) {
        super(game);
        this.career = career;
        this.shift = new Shift(GameRules.base(), career.loadout(), career.seedForShift());
    }

    public static BriefingScreen demo(PixelTowerGame game) {
        Career c = new Career(5);
        c.tier = 4; c.shiftNo = 7; c.totalSorties = 3100; c.sp = 420;
        return new BriefingScreen(game, c);
    }

    @Override
    protected void update(float delta, Pointer p) {
        time += delta;
        boolean go = start.update(p);
        for (int i = 0; i < p.keys().size; i++) {
            int k = p.keys().get(i);
            if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) go = true;
            if (k == Input.Keys.ESCAPE) { game.go(new MainMenuScreen(game)); return; }
        }
        if (go) {
            CareerBackdrop.save(game, career);
            game.go(new PlayScreen(game, career, shift));
        } else if (upgrade.update(p)) game.go(new UpgradeScreen(game, career));
        else if (menu.update(p)) game.go(new MainMenuScreen(game));
    }

    @Override
    protected void draw(SpriteBatch batch) {
        CareerBackdrop.draw(game, batch, career, 0.6f);
        BitmapFont font = game.fonts().ui();
        Texture badge = game.art().tex("icons/tier_" + career.tier + "_" + TIER_FILES[career.tier - 1] + ".png");
        batch.draw(badge, 40, 140);
        font.setColor(Color.WHITE);
        font.draw(batch, "근무 " + career.shiftNo, 70, 162);
        small(batch, font, Tiers.nameKo(career.tier) + " · " + (career.night() ? "야간 근무" : "주간 근무")
                + " · 연속 무사고 " + career.streak, 70, 150, 0, Align.left, career.night() ? new Color(0.7f, 0.75f, 1f, 1f) : TEXT);
        small(batch, font, "SP " + career.sp, 240, 162, 60, Align.right, Color.GOLD);

        rect(batch, 30, 40, 125, 94, new Color(0.08f, 0.1f, 0.16f, 0.85f));
        rect(batch, 165, 40, 125, 94, new Color(0.08f, 0.1f, 0.16f, 0.85f));
        small(batch, font, "오늘의 예보", 36, 130, 0, Align.left, Color.ORANGE);
        List<ShiftEvents.Event> fc = shift.forecast();
        if (fc.isEmpty()) small(batch, font, "특이 사항 없음", 36, 118, 0, Align.left, DIM);
        for (int i = 0; i < fc.size(); i++) {
            ShiftEvents.Event e = fc.get(i);
            String extra = e.kind() == ShiftEvents.Kind.CROSSWIND ? " R" + (e.runway() + 1) : "";
            small(batch, font, Shift.clock(shift.rules(), e.start()) + "  " + e.kind().nameKo() + extra, 36, 118 - i * 10, 0, Align.left, TEXT);
        }
        small(batch, font, "예보는 바뀌지 않는다", 36, 50, 0, Align.left, DIM);

        GameRules r = shift.rules();
        int perHour = (int) Math.round((r.landingRate() + r.takeoffRate()) * 60);
        List<String> info = new ArrayList<>(List.of(
                "교통량  시간당 약 " + perHour + "대",
                "활주로  " + Tiers.runways(career.tier) + "개",
                "자동 관제  " + shift.airport().policyName(),
                "근무 시간  " + Shift.clock(r, 0) + " ~ " + Shift.clock(r, r.shiftTicks())));
        List<String> types = new ArrayList<>();
        for (EmergencyType t : EmergencyType.values()) if (t.unlockTier() <= career.tier) types.add(t.nameKo());
        small(batch, font, "공항 정보", 171, 130, 0, Align.left, Color.ORANGE);
        for (int i = 0; i < info.size(); i++) small(batch, font, info.get(i), 171, 118 - i * 10, 0, Align.left, TEXT);
        small(batch, font, "긴급 유형", 171, 74, 0, Align.left, Color.ORANGE);
        for (int i = 0; i < types.size(); i++)
            small(batch, font, types.get(i), 171 + (i % 2) * 58, 64 - (i / 2) * 9, 0, Align.left, DIM);
        int left = career.sortiesToNextTier();
        small(batch, font, career.tier >= Tiers.MAX ? "최고 등급" : "다음 등급까지 처리 " + left + "대", 0, 36, PixelViewport.WIDTH, Align.center, DIM);

        start.draw(batch, game.art(), font);
        upgrade.draw(batch, game.art(), font);
        menu.draw(batch, game.art(), font);
    }
}
