package pixeltower.game;

/**
 * 실시간(초) → 틱. 프레임마다 delta를 쌓아 틱 길이가 차면 1을 돌려준다.
 * 한 프레임이 아무리 길어도(창 드래그·디버거로 수 초 멈춤) 최대 1틱만 진행한다:
 * 밀린 틱을 한꺼번에 돌리면 카드가 보이지도 않고 사고가 날 수 있기 때문.
 */
public final class TickTimer {
    private final float tickSeconds;
    private float acc;
    private boolean paused;
    private float scale = 1;

    public TickTimer(float tickSeconds) { this.tickSeconds = tickSeconds; }

    /** @return 이번 프레임에 진행할 틱 수 (0 또는 1) */
    public int advance(float delta) {
        if (paused) return 0;
        float len = tickSeconds * scale;
        acc += Math.min(Math.max(delta, 0), len);           // 한 프레임에 한 틱 분량까지만 쌓는다
        if (acc < len) return 0;
        acc -= len;
        return 1;
    }

    /** 다음 틱까지 진행률 0..1 (틱 사이 보간용) */
    public float alpha()                 { return Math.min(1f, acc / (tickSeconds * scale)); }
    /** 틱 길이 배율 (슬로모션 = 3) */
    public void setScale(float s)        { scale = s; }
    public float scale()                 { return scale; }
    public boolean paused()              { return paused; }
    public void setPaused(boolean p)     { paused = p; }
    public float tickSeconds()           { return tickSeconds; }
}
