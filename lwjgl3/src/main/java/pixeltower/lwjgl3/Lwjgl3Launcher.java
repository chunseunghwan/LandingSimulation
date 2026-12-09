package pixeltower.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import pixeltower.PixelTowerGame;

/**
 * 데스크톱 실행 진입점. LWJGL3 백엔드가 창을 만들고 OpenGL을 연결한 뒤 PixelTowerGame을 돌린다.
 *
 * 인자 (화면 검증용):
 *   --screenshot=경로.png  N프레임 그린 뒤 PNG로 저장하고 종료
 *   --screen=menu|sim|report|report-compare|live|live-done|play|play-select|play-big|day-done|shop|skills|demoted|tierup   시작 화면
 *   --frames=N             스크린샷 전 그릴 프레임 수 (기본 30)
 */
public class Lwjgl3Launcher {
    public static void main(String[] args) {
        String shot = null, screen = "menu";
        int frames = 30;
        for (String a : args) {
            if (a.startsWith("--screenshot=")) shot = a.substring("--screenshot=".length());
            else if (a.startsWith("--screen=")) screen = a.substring("--screen=".length());
            else if (a.startsWith("--frames=")) frames = Integer.parseInt(a.substring("--frames=".length()));
        }

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Pixel Tower");
        config.setWindowedMode(1280, 720);
        config.useVsync(true);
        config.setForegroundFPS(60);
        config.setResizable(shot == null);   // 스크린샷 모드는 크기 고정 (결과를 비교하기 쉽게)
        new Lwjgl3Application(new PixelTowerGame(new PixelTowerGame.LaunchOptions(shot, screen, frames)), config);
    }
}
