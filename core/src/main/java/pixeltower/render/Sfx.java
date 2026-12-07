package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.util.HashMap;
import java.util.Map;

/** 효과음: assets/sounds/<이름>.wav를 처음 쓸 때 읽는다. 파일이 없으면 조용히 넘어간다 */
public final class Sfx {
    private final Map<String, Sound> sounds = new HashMap<>();
    private final Map<String, Long> loops = new HashMap<>();
    private float volume = 0.6f;
    private boolean muted;

    public void play(String name) { play(name, 1f); }

    /** pitch 1 = 원래 높이 (콤보가 오를수록 높게) */
    public void play(String name, float pitch) {
        Sound s = sound(name);
        if (s != null) s.play(volume, Math.max(0.5f, Math.min(2f, pitch)), 0);
    }

    /** 반복 재생 (이미 돌고 있으면 그대로) */
    public void loop(String name) {
        if (loops.containsKey(name)) return;
        Sound s = sound(name);
        if (s != null) loops.put(name, s.loop(volume * 0.5f));
    }

    public void stop(String name) {
        Long id = loops.remove(name);
        Sound s = sounds.get(name);
        if (id != null && s != null) s.stop(id);
    }

    private Sound sound(String name) {
        if (muted || Gdx.audio == null) return null;
        if (sounds.containsKey(name)) return sounds.get(name);
        Sound s = null;
        FileHandle f = Gdx.files.internal("sounds/" + name + ".wav");
        if (f.exists()) try { s = Gdx.audio.newSound(f); } catch (RuntimeException e) { s = null; }
        sounds.put(name, s);           // 없는 파일도 기억해 다시 찾지 않는다
        return s;
    }

    public void setMuted(boolean m) {
        muted = m;
        if (m) for (String k : new java.util.ArrayList<>(loops.keySet())) stop(k);
    }
    public boolean muted()           { return muted; }

    public void dispose() {
        for (Sound s : sounds.values()) if (s != null) s.dispose();
        sounds.clear();
    }
}
