package pixeltower.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.utils.IntArray;

/**
 * 입력 상태. libGDX는 입력을 InputProcessor 콜백(이벤트)으로 알려 주는데,
 * 화면 코드에서 쓰기 쉽게 "이번 프레임에 눌림/떼어짐/휠"로 모아 둔다. 매 프레임 끝에 endFrame()으로 비운다.
 */
public class Pointer extends InputAdapter {
    private boolean down, justPressed, justReleased, rightDown, rightJustPressed;
    private float scroll;
    private final IntArray keys = new IntArray();

    /** 마우스 위치 (내부 320×180 좌표) */
    public float x() { return PixelViewport.toInternal(Gdx.input.getX(), Gdx.input.getY(),
            Gdx.graphics.getWidth(), Gdx.graphics.getHeight())[0]; }
    public float y() { return PixelViewport.toInternal(Gdx.input.getX(), Gdx.input.getY(),
            Gdx.graphics.getWidth(), Gdx.graphics.getHeight())[1]; }

    public boolean down()         { return down; }
    public boolean justPressed()  { return justPressed; }
    public boolean justReleased() { return justReleased; }
    /** 오른쪽 버튼 (쌍안경) */
    public boolean rightDown()        { return rightDown; }
    public boolean rightJustPressed() { return rightJustPressed; }
    /** 휠 (아래로 굴리면 +) */
    public float scroll()         { return scroll; }
    /** 이번 프레임에 눌린 키 (Input.Keys 값) */
    public IntArray keys()        { return keys; }

    public void endFrame() {
        justPressed = justReleased = rightJustPressed = false;
        scroll = 0;
        keys.clear();
    }

    @Override public boolean touchDown(int x, int y, int pointer, int button) {
        if (button == 0) { down = true; justPressed = true; }
        if (button == 1) { rightDown = true; rightJustPressed = true; }
        return true;
    }
    @Override public boolean touchUp(int x, int y, int pointer, int button) {
        if (button == 0) { down = false; justReleased = true; }
        if (button == 1) rightDown = false;
        return true;
    }
    @Override public boolean scrolled(float ax, float ay) { scroll += ay; return true; }
    @Override public boolean keyDown(int keycode) { keys.add(keycode); return true; }
}
