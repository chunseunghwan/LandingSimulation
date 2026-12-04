package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * 텍스처(GPU에 올린 이미지) 캐시. Gdx.files.internal은 classpath(jar 안)나 작업 폴더에서 찾으므로
 * jar/exe를 어디서 실행해도 에셋을 읽는다. 텍스처는 GPU 메모리라서 직접 dispose해야 한다.
 */
public class Art implements Disposable {
    private final Map<String, Texture> cache = new HashMap<>();
    private Texture white;

    /** 1×1 흰 텍스처: batch.setColor로 색을 입혀 사각형(패널·막대·그래프 점)을 그릴 때 사용 */
    public Texture white() {
        if (white == null) {
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pm.setColor(1, 1, 1, 1);
            pm.fill();
            white = new Texture(pm);
            pm.dispose();
        }
        return white;
    }

    public Texture tex(String path) {
        return cache.computeIfAbsent(path, p -> {
            Texture t = new Texture(Gdx.files.internal(p));
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return t;
        });
    }

    @Override
    public void dispose() {
        cache.values().forEach(Texture::dispose);
        cache.clear();
        if (white != null) white.dispose();
        white = null;
    }
}
