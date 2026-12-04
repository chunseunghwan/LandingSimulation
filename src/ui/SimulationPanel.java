package ui;

import landing.*;

import javax.swing.*;
import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * 과제 시뮬레이션 화면: 시뮬레이션 시간과 알고리즘을 정해 실행하면 과제 형식 출력(SimulationReport)을 그대로 보여준다.
 * "비교"는 같은 도착으로 Baseline과 LRU를 돌린 비교표, "저장"은 출력 텍스트를 파일로 저장(제출용).
 */
public class SimulationPanel extends JPanel {
    private static final Color BG = new Color(28, 30, 38), BAR = new Color(44, 48, 60), FG = new Color(230, 232, 240);

    // 과제 조건만 노출: 시간당 도착 0~3대 고정, 주기 출력은 PRINT_INTERVAL마다, 도착은 실행마다 새로 랜덤
    private static final int MAX_PER_STEP = 3, PRINT_INTERVAL = 10;
    private final java.util.Random seeds = new java.util.Random();

    private final JSpinner steps = new JSpinner(new SpinnerNumberModel(100, 1, 5000, 10));
    private final JComboBox<String> algorithm = new JComboBox<>(new String[]{"Baseline", "LRU"});
    private final JButton run = new JButton("실행"), compare = new JButton("Baseline vs LRU 비교"),
            save = new JButton("텍스트 저장"), back = new JButton("메인으로");
    private final JTextArea output = new JTextArea();
    private final JLabel status = new JLabel("옵션을 정하고 [실행]을 누르세요.");

    public SimulationPanel(Runnable onBack) {
        super(new BorderLayout());
        setBackground(BG);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bar.setBackground(BAR);
        addField(bar, "시뮬레이션 시간", steps);
        addField(bar, "알고리즘", algorithm);
        for (JButton b : new JButton[]{run, compare, save, back}) bar.add(b);
        add(bar, BorderLayout.NORTH);

        output.setEditable(false);
        output.setFont(monoFont(16));   // 짝수 크기여야 한글 폭 = 영문 × 2 (홀수면 표가 어긋남)
        output.setBackground(new Color(18, 20, 26));
        output.setForeground(FG);
        output.setCaretColor(FG);
        output.setMargin(new Insets(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        status.setForeground(FG);
        status.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BAR);
        south.add(status);
        add(south, BorderLayout.SOUTH);

        run.addActionListener(e -> execute(false));
        compare.addActionListener(e -> execute(true));
        save.addActionListener(e -> saveOutput());
        back.addActionListener(e -> onBack.run());
        save.setEnabled(false);
    }

    /** 한글이 영문의 정확히 두 배 폭인 고정폭 글꼴 (표 정렬용). 기본 Monospaced는 한글 폭이 맞지 않음 */
    static Font monoFont(int size) {
        for (String name : new String[]{"D2Coding", "NanumGothicCoding", "DotumChe", "GulimChe"}) {
            Font f = new Font(name, Font.PLAIN, size);
            if (!f.getFamily().equals(Font.DIALOG)) return f;
        }
        return new Font(Font.MONOSPACED, Font.PLAIN, size);
    }

    private static void addField(JPanel bar, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setForeground(FG);
        bar.add(l);
        if (field instanceof JSpinner sp) ((JSpinner.DefaultEditor) sp.getEditor()).getTextField().setColumns(5);
        bar.add(field);
    }

    private SimulationReport.Options options() {
        // 실행마다 새 도착 데이터. 비교 실행에서는 이 값 하나를 두 알고리즘이 함께 쓴다
        return new SimulationReport.Options(seeds.nextLong(), (Integer) steps.getValue(), PRINT_INTERVAL, MAX_PER_STEP);
    }

    /** 메인 메뉴의 "알고리즘 비교"에서 바로 비교 실행 */
    public void runCompare() { execute(true); }

    private void execute(boolean comparison) {
        SimulationReport.Options o = options();
        String what = comparison ? "Baseline vs LRU 비교" : algorithm.getSelectedItem() + " 시뮬레이션";
        setBusy(true, what + " 실행 중…");

        // 시뮬레이션은 화면을 멈추지 않도록 백그라운드 스레드에서 실행
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                PrintStream out = new PrintStream(buf, true, StandardCharsets.UTF_8);
                if (comparison) SimulationReport.compare(o, out);
                else SimulationReport.run(o, algorithm.getSelectedIndex() == 0 ? new BaselinePolicy() : new LruPolicy(), out);
                return buf.toString(StandardCharsets.UTF_8);
            }

            @Override protected void done() {
                try {
                    output.setText(get());
                    output.setCaretPosition(0);
                    setBusy(false, what + " 완료 · " + output.getLineCount() + "줄");
                } catch (Exception ex) {
                    output.setText("실행 중 오류: " + ex);
                    setBusy(false, "오류");
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy, String message) {
        run.setEnabled(!busy);
        compare.setEnabled(!busy);
        save.setEnabled(!busy && !output.getText().isEmpty());
        status.setText(message);
    }

    private void saveOutput() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("simulation_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Files.writeString(fc.getSelectedFile().toPath(), output.getText(), StandardCharsets.UTF_8);
            status.setText("저장됨: " + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + ex.getMessage());
        }
    }
}
