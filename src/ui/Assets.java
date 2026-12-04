package ui;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * PixelTower_assets 폴더의 이미지를 읽어 캐시한다.
 * 작업 디렉터리가 프로젝트 루트(IntelliJ 기본값)라고 가정하고, 못 찾으면 null을 돌려준다
 * (그리는 쪽에서 단색 도형으로 대체).
 */
public final class Assets {
    private Assets() {}

    private static final String[] ROOTS = {"PixelTower_assets", "../PixelTower_assets"};
    private static final Map<String, BufferedImage> cache = new HashMap<>();

    public static BufferedImage get(String path) {
        return cache.computeIfAbsent(path, Assets::load);
    }

    private static BufferedImage load(String path) {
        for (String root : ROOTS) {
            File f = new File(root, path);
            if (!f.isFile()) continue;
            try {
                return ImageIO.read(f);
            } catch (Exception e) {
                System.err.println("에셋 읽기 실패: " + f + " (" + e.getMessage() + ")");
            }
        }
        return null;
    }
}
