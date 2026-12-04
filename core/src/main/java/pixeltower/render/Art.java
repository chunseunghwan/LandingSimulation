package pixeltower.render;

import com.badlogic.gdx.Gdx;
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
    }
}
