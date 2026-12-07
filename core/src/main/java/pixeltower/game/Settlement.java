package pixeltower.game;

import java.util.List;

/** 근무 결산 (설계 §5.2): 항목 합계 → SP(합계 × SP_RATE × 성과 평가 배율), 등급 도장 */
public record Settlement(List<Line> lines, int total, int sp, char grade) {
    public record Line(String label, int value) {}

    /** 합계 → SP 환산 비율 (업그레이드 비용 표의 단위에 맞춘다) */
    public static final double SP_RATE = 0.02;

    public static Settlement of(Shift s, Career c) {
        Loadout l = c.loadout();
        List<Line> lines = List.of(
                new Line("수당 합계", s.coins()),
                new Line("직접 관제 " + s.manualCount() + "대", s.manualCount() * 3),
                new Line("긴급 구조 " + s.emergenciesHandled() + "건", s.emergenciesHandled() * 25),
                new Line("PERFECT " + s.perfectCount() + "회", s.perfectCount() * 5),
                new Line("최고 콤보 " + s.scoring().bestCombo(), s.scoring().bestCombo() * 10),
                new Line("무사고 보너스", 150 * c.tier));
        int total = lines.stream().mapToInt(Line::value).sum();
        return new Settlement(lines, total, (int) Math.round(Math.max(0, total) * SP_RATE * l.spMul),
                grade(total, s.landed() + s.tookOff()));
    }

    /** 합계 ÷ (처리 대수 × 12): S ≥ 2.0, A ≥ 1.6, B ≥ 1.25, C ≥ 1.0 */
    public static char grade(int total, int sorties) {
        if (sorties <= 0) return 'D';
        double r = total / (sorties * 12.0);
        return r >= 2.0 ? 'S' : r >= 1.6 ? 'A' : r >= 1.25 ? 'B' : r >= 1.0 ? 'C' : 'D';
    }
}
