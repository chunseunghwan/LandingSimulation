package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Disposable;

/**
 * 한글 픽셀 폰트 (Galmuri, OFL). libGDX는 TTF를 바로 못 그리므로 FreeType 확장이 글자 이미지를 만들어
 * BitmapFont(글자 그림 모음)로 바꾼다. incremental=true → 처음 보는 글자를 그릴 때 그때그때 추가
 * (한글 11,172자를 미리 만들지 않음). 이 경우 generator를 폰트보다 먼저 dispose하면 안 된다.
 */
public class Fonts implements Disposable {
    /** Galmuri11은 12px 격자로 그려진 폰트: 이 크기에서 픽셀이 정확히 맞는다 */
    public static final int SIZE = 12;

    private final FreeTypeFontGenerator uiGen, monoGen;
    private final BitmapFont ui, mono;

    public Fonts() {
        uiGen = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Galmuri11.ttf"));
        monoGen = new FreeTypeFontGenerator(Gdx.files.internal("fonts/GalmuriMono11.ttf"));
        ui = make(uiGen);
        mono = make(monoGen);
    }

    private static BitmapFont make(FreeTypeFontGenerator gen) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = SIZE;
        p.mono = true;                                   // 안티앨리어싱 없음 (픽셀 폰트)
        p.hinting = FreeTypeFontGenerator.Hinting.None;
        p.incremental = true;
        p.minFilter = Texture.TextureFilter.Nearest;     // 확대해도 뭉개지지 않게
        p.magFilter = Texture.TextureFilter.Nearest;
        p.packer = new PixmapPacker(1024, 1024, Pixmap.Format.RGBA8888, 1, false);
        BitmapFont f = gen.generateFont(p);
        f.setUseIntegerPositions(true);
        return f;
    }

    /** UI 글꼴 (Galmuri11) */
    public BitmapFont ui()   { return ui; }
    /** 고정폭 글꼴 (GalmuriMono11) — 시뮬레이션 출력 */
    public BitmapFont mono() { return mono; }

    @Override
    public void dispose() {
        ui.dispose();
        mono.dispose();
        uiGen.dispose();
        monoGen.dispose();
    }
}
