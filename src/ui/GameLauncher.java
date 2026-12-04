package ui;

import javax.swing.*;
import java.awt.*;

/**
 * Pixel Tower 시작점. 메인 메뉴 → 과제 시뮬레이션 / 알고리즘 비교 화면을 CardLayout으로 전환한다.
 * IntelliJ에서 실행할 때 작업 디렉터리는 프로젝트 루트여야 에셋(PixelTower_assets)을 찾는다.
 */
public class GameLauncher {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameLauncher::open);
    }

    private static void open() {
        JFrame frame = new JFrame("Pixel Tower");
        CardLayout cards = new CardLayout();
        JPanel root = new JPanel(cards);

        SimulationPanel sim = new SimulationPanel(() -> cards.show(root, "menu"));
        MainMenuPanel menu = new MainMenuPanel(
                () -> {},                                   // 게임 모드: 준비 중 (비활성)
                () -> cards.show(root, "sim"),
                () -> { cards.show(root, "sim"); sim.runCompare(); },
                frame::dispose);

        root.add(menu, "menu");
        root.add(sim, "sim");
        frame.setContentPane(root);
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.pack();
        frame.setMinimumSize(new Dimension(640, 400));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
