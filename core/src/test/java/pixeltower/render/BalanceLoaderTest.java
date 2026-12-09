package pixeltower.render;

import org.junit.jupiter.api.Test;
import pixeltower.tower.Balance;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/** 설정 파일과 코드 기본값이 같아야 한다 (한쪽만 고치는 실수 방지) */
class BalanceLoaderTest {

    static Path file() {
        for (Path p : new Path[]{Path.of("../assets/data/balance.json"), Path.of("assets/data/balance.json")})
            if (Files.exists(p)) return p;
        throw new IllegalStateException("balance.json 없음");
    }

    static Object value(Field f, Balance b) throws IllegalAccessException {
        Object v = f.get(b);
        if (v instanceof double[] d) return java.util.Arrays.toString(d);
        if (v instanceof int[] i) return java.util.Arrays.toString(i);
        if (v instanceof String[] s) return java.util.Arrays.toString(s);
        return v;
    }

    @Test
    void fileMatchesDefaultsForEveryField() throws Exception {
        String json = Files.readString(file(), StandardCharsets.UTF_8);
        Balance parsed = BalanceLoader.parse(json), def = Balance.defaults();
        for (Field f : Balance.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            assertTrue(json.contains("\"" + f.getName() + "\""), "파일에 없는 키: " + f.getName());
            assertTrue(Objects.equals(value(f, def), value(f, parsed)), f.getName() + ": " + value(f, def) + " ≠ " + value(f, parsed));
        }
    }

    @Test
    void missingKeysKeepDefaultsAndValuesOverride() {
        Balance b = BalanceLoader.parse("{\"arrivalInterval\": 7.5, \"tierRunways\": [1,2,3,4,5]}");
        assertEquals(7.5, b.arrivalInterval);
        assertArrayEquals(new int[]{1, 2, 3, 4, 5}, b.tierRunways);
        assertEquals(Balance.defaults().runwayTime, b.runwayTime);
    }
}
