package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonReader;
import pixeltower.tower.Balance;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** assets/data/balance.json → Balance. 없는 키는 기본값, 파일이 없거나 깨지면 기본값 전체 */
public final class BalanceLoader {
    private BalanceLoader() {}

    public static Balance load() {
        FileHandle f = Gdx.files == null ? null : Gdx.files.internal("data/balance.json");
        if (f == null || !f.exists()) return Balance.defaults();
        try {
            return parse(f.readString("UTF-8"));
        } catch (RuntimeException e) {
            Gdx.app.error("PixelTower", "balance.json 읽기 실패, 기본값 사용", e);
            return Balance.defaults();
        }
    }

    /** JSON 글 → Balance. 모르는 키("_comment" 등)는 무시 */
    public static Balance parse(String json) {
        Balance out = Balance.defaults();
        JsonValue root = new JsonReader().parse(json);
        Json reader = new Json();
        for (Field f : Balance.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            JsonValue v = root.get(f.getName());
            if (v == null) continue;
            try {
                f.set(out, reader.readValue(f.getType(), v));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return out;
    }
}
