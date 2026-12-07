package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.util.HashMap;
import java.util.Map;

/** 효과음: assets/sounds/<이름>.wav를 처음 쓸 때 읽는다. 파일이 없으면 조용히 넘어간다 */
public final class Sfx {
    private final Map<String, Sound> sounds = new HashMap<>();
    private float volume = 0.6f;
    private boolean muted;

    public void play(String name) { play(name, 1f); }

    /** pitch 1 = 원래 높이 (콤보가 오를수록 높게) */
    public void play(String name, float pitch) {
        if (muted || Gdx.audio == null) return;
        Sound s = sounds.computeIfAbsent(name, n -> {
            FileHandle f = Gdx.files.internal("sounds/" + n + ".wav");
            if (!f.exists()) return null;
            try { return Gdx.audio.newSound(f); } catch (RuntimeException e) { return null; }
        });
        if (s != null) s.play(volume, Math.max(0.5f, Math.min(2f, pitch)), 0);
    }

    public void setMuted(boolean m) { muted = m; }
    public boolean muted()           { return muted; }

    public void dispose() {
        for (Sound s : sounds.values()) if (s != null) s.dispose();
        sounds.clear();
    }
}
