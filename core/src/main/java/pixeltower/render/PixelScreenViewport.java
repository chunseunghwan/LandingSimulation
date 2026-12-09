package pixeltower.render;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * libGDX Viewport: "화면의 어느 사각형에 그릴지(glViewport)"와 "카메라가 보는 월드 크기"를 묶은 것.
 * 월드는 320×180 고정, 화면에서는 PixelViewport가 계산한 정수 배율·레터박스 위치에 그린다.
 * hiRes 카메라는 같은 사각형을 640×360 단위로 보는 카메라 → 긴 텍스트를 절반 크기 픽셀로 그릴 때 사용.
 */
public class PixelScreenViewport extends Viewport {
    private final OrthographicCamera hiRes = new OrthographicCamera();

    public PixelScreenViewport() {
        setWorldSize(PixelViewport.WIDTH, PixelViewport.HEIGHT);
        setCamera(new OrthographicCamera());
    }

    @Override
    public void update(int screenWidth, int screenHeight, boolean centerCamera) {
        int s = PixelViewport.scaleFor(screenWidth, screenHeight);
        // libGDX의 화면 좌표(glViewport)는 아래→위라서 y 여백을 그대로 쓴다 (위·아래 대칭)
        setScreenBounds(PixelViewport.offsetX(screenWidth, screenHeight),
                PixelViewport.offsetY(screenWidth, screenHeight),
                PixelViewport.WIDTH * s, PixelViewport.HEIGHT * s);
        apply(true);   // glViewport 설정 + 카메라를 월드 중앙에
        hiRes.setToOrtho(false, PixelViewport.WIDTH * 2, PixelViewport.HEIGHT * 2);
        hiRes.update();
    }

    public int scale() { return Math.max(1, getScreenWidth() / PixelViewport.WIDTH); }

    /** 640×360 단위 카메라 (텍스트 뷰용) */
    public OrthographicCamera hiResCamera() { return hiRes; }
}
