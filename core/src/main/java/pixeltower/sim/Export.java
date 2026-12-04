package pixeltower.sim;

import pixeltower.model.Statistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 시뮬레이션 결과 내보내기 (TXT, CSV). 저장 위치는 사용자 폴더 ~/.pixeltower/exports */
public final class Export {
    private Export() {}

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public static Path exportsDir() {
        return Path.of(System.getProperty("user.home"), ".pixeltower", "exports");
    }

    /** dir이 없으면 만들고 baseName_시각.txt로 저장. 실패하면 IOException (화면에서 오류 문구로 표시) */
    public static Path writeText(Path dir, String baseName, String text) throws IOException {
        return write(dir, baseName, ".txt", text);
    }

    public static Path writeCsv(Path dir, String baseName, Map<String, Statistics> stats) throws IOException {
        // BOM을 붙여 엑셀에서 열어도 한글이 깨지지 않게
        return write(dir, baseName, ".csv", "﻿" + toCsv(stats));
    }

    /** 헤더 "지표,Baseline,LRU" + 비교표 9개 지표 (소수 2자리) */
    public static String toCsv(Map<String, Statistics> stats) {
        List<String> names = new ArrayList<>(stats.keySet());
        StringBuilder sb = new StringBuilder("지표");
        for (String n : names) sb.append(',').append(n);
        sb.append('\n');
        for (SimulationReport.Metric m : SimulationReport.METRICS) {
            sb.append(m.label());
            for (String n : names) sb.append(',').append(String.format(Locale.ROOT, "%.2f", m.value(stats.get(n))));
            sb.append('\n');
        }
        return sb.toString();
    }

    private static Path write(Path dir, String baseName, String ext, String text) throws IOException {
        Files.createDirectories(dir);
        String stamp = LocalDateTime.now().format(STAMP);
        Path f = dir.resolve(baseName + "_" + stamp + ext);
        for (int i = 2; Files.exists(f); i++) f = dir.resolve(baseName + "_" + stamp + "_" + i + ext);  // 같은 초에 두 번 저장
        Files.writeString(f, text, StandardCharsets.UTF_8);
        return f;
    }
}
