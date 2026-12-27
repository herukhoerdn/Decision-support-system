package org.spkaras.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.spkaras.model.ArasResult;
import org.spkaras.model.Criteria;
import org.spkaras.service.ArasCalculationService.MatrixRow;

import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ArasPdfExporter {

    private static final float MARGIN = 36f;
    private static final float ROW_HEIGHT = 20f;
    private static final float HEADER_HEIGHT = 22f;
    private static final Color PRIMARY = new Color(32, 170, 165);   // Teal utama aplikasi
    private static final Color DARK_HEADER = new Color(30, 58, 95); // Biru tua formal
    private static final Color SUB_HEADER = new Color(224, 242, 254);
    private static final Color OPTIMUM_BG = new Color(240, 253, 250);
    private static final Color ALT_ROW_BG = new Color(248, 250, 252);
    private static final Color BORDER_COLOR = new Color(203, 213, 225);

    private PDDocument document;
    private PDPage currentPage;
    private PDPageContentStream content;
    private float pageWidth;
    private float pageHeight;
    private float y;

    public void export(List<ArasResult> results, String periodName, File file) throws Exception {
        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException("Data hasil ARAS kosong.");
        }
        List<ArasResult> sorted = results.stream()
                .sorted(Comparator.comparingInt(ArasResult::getRanking))
                .toList();
        exportFull(
                periodName,
                "Ringkasan Hasil Perhitungan ARAS",
                List.of(),
                new double[0],
                new double[0],
                0.0,
                List.of(),
                List.of(),
                List.of(),
                sorted,
                sorted,
                file
        );
    }

    public void exportFull(
            String periodName,
            String infoLine,
            List<Criteria> criteria,
            double[] weights,
            double[] columnSums,
            double s0,
            List<MatrixRow> stage1Decision,
            List<MatrixRow> stage2Normalized,
            List<MatrixRow> stage3Weighted,
            List<ArasResult> stage4Ordered,
            List<ArasResult> stage5Ranked,
            File file
    ) throws Exception {
        if (stage5Ranked == null || stage5Ranked.isEmpty()) {
            throw new IllegalArgumentException("Data hasil ARAS kosong.");
        }

        List<ArasResult> sortedResults = stage5Ranked.stream()
                .sorted(Comparator.comparingInt(ArasResult::getRanking))
                .toList();

        this.document = new PDDocument();
        try {
            newPage();
            drawReportBanner(periodName, infoLine);

            float usableWidth = pageWidth - (2 * MARGIN);
            float[] matrixWidths = {58f, usableWidth - 58f - (5 * 78f), 78f, 78f, 78f, 78f, 78f};
            String[] codes = ArasCalculationService.CRITERIA_CODES.toArray(new String[0]);

            // Matriks Keputusan (X) dan Nilai Optimum A0
            if (!stage1Decision.isEmpty()) {
                float estHeight = HEADER_HEIGHT + (stage1Decision.size() + 3) * ROW_HEIGHT + 30f;
                ensureSpace(Math.min(estHeight, 260f));
                drawSectionTitle("TAHAP 1. Membentuk Matriks Keputusan (X) dan Nilai Optimum A0");

                String[] headers = {"Kode", "Keterangan / Nama Pegawai", codes[0], codes[1], codes[2], codes[3], codes[4]};
                drawTableRow(headers, matrixWidths, HEADER_HEIGHT, DARK_HEADER, Color.WHITE, true, new int[]{0, 2, 3, 4, 5, 6});

                if (weights != null && weights.length == 5) {
                    String[] weightRow = new String[7];
                    weightRow[0] = "Bobot";
                    weightRow[1] = "Bobot ROC (W)";
                    for (int j = 0; j < 5; j++) weightRow[j + 2] = fmt(weights[j], 3);
                    drawTableRow(weightRow, matrixWidths, ROW_HEIGHT, SUB_HEADER, Color.BLACK, true, new int[]{0, 2, 3, 4, 5, 6});
                }

                if (criteria != null && criteria.size() == 5) {
                    String[] typeRow = new String[7];
                    typeRow[0] = "Jenis";
                    typeRow[1] = "Atribut Kriteria";
                    for (int j = 0; j < 5; j++) typeRow[j + 2] = criteria.get(j).getType();
                    drawTableRow(typeRow, matrixWidths, ROW_HEIGHT, SUB_HEADER, Color.BLACK, false, new int[]{0, 2, 3, 4, 5, 6});
                }

                for (int r = 0; r < stage1Decision.size(); r++) {
                    MatrixRow mr = stage1Decision.get(r);
                    String[] vals = new String[7];
                    vals[0] = mr.alternativeCode();
                    vals[1] = mr.employeeName();
                    for (int j = 0; j < 5; j++) {
                        double v = mr.values()[j];
                        if (j > 0 && Math.abs(v - Math.rint(v)) < 1e-9) {
                            vals[j + 2] = fmt(v, 0);
                        } else {
                            vals[j + 2] = fmt(v, 3);
                        }
                    }
                    boolean isA0 = "A0".equals(mr.alternativeCode());
                    Color bg = isA0 ? OPTIMUM_BG : (r % 2 == 0 ? Color.WHITE : ALT_ROW_BG);
                    drawTableRow(vals, matrixWidths, ROW_HEIGHT, bg, Color.BLACK, isA0, new int[]{0, 2, 3, 4, 5, 6});
                }
                y -= 16f;
            }

            // Normalisasi Matriks Keputusan (R)
            if (!stage2Normalized.isEmpty()) {
                float estHeight = HEADER_HEIGHT + (stage2Normalized.size() + 2) * ROW_HEIGHT + 30f;
                ensureSpace(Math.min(estHeight, 260f));
                drawSectionTitle("TAHAP 2. Normalisasi Matriks Keputusan (R = nilai / jumlah kolom)");

                String[] headers = {"Kode", "Keterangan / Nama Pegawai", codes[0], codes[1], codes[2], codes[3], codes[4]};
                drawTableRow(headers, matrixWidths, HEADER_HEIGHT, DARK_HEADER, Color.WHITE, true, new int[]{0, 2, 3, 4, 5, 6});

                for (int r = 0; r < stage2Normalized.size(); r++) {
                    MatrixRow mr = stage2Normalized.get(r);
                    String[] vals = new String[7];
                    vals[0] = mr.alternativeCode();
                    vals[1] = mr.employeeName();
                    for (int j = 0; j < 5; j++) vals[j + 2] = fmt(mr.values()[j], 3);
                    boolean isA0 = "A0".equals(mr.alternativeCode());
                    Color bg = isA0 ? OPTIMUM_BG : (r % 2 == 0 ? Color.WHITE : ALT_ROW_BG);
                    drawTableRow(vals, matrixWidths, ROW_HEIGHT, bg, Color.BLACK, isA0, new int[]{0, 2, 3, 4, 5, 6});
                }

                if (columnSums != null && columnSums.length == 5) {
                    String[] sumRow = new String[7];
                    sumRow[0] = "Jumlah";
                    sumRow[1] = "Jumlah Kolom Pra-Normalisasi";
                    for (int j = 0; j < 5; j++) {
                        double v = columnSums[j];
                        sumRow[j + 2] = (j > 0 && Math.abs(v - Math.rint(v)) < 1e-9) ? fmt(v, 0) : fmt(v, 3);
                    }
                    drawTableRow(sumRow, matrixWidths, ROW_HEIGHT, SUB_HEADER, Color.BLACK, true, new int[]{0, 2, 3, 4, 5, 6});
                }
                y -= 16f;
            }

            // Matriks Ternormalisasi Terbobot (D = R x W)
            if (!stage3Weighted.isEmpty()) {
                float estHeight = HEADER_HEIGHT + (stage3Weighted.size() + 2) * ROW_HEIGHT + 30f;
                ensureSpace(Math.min(estHeight, 260f));
                drawSectionTitle("TAHAP 3. Matriks Ternormalisasi Terbobot (D = R x W)");

                String[] headers = {"Kode", "Keterangan / Nama Pegawai", codes[0], codes[1], codes[2], codes[3], codes[4]};
                drawTableRow(headers, matrixWidths, HEADER_HEIGHT, DARK_HEADER, Color.WHITE, true, new int[]{0, 2, 3, 4, 5, 6});

                if (weights != null && weights.length == 5) {
                    String[] weightRow = new String[7];
                    weightRow[0] = "Bobot";
                    weightRow[1] = "Bobot ROC (W)";
                    for (int j = 0; j < 5; j++) weightRow[j + 2] = fmt(weights[j], 3);
                    drawTableRow(weightRow, matrixWidths, ROW_HEIGHT, SUB_HEADER, Color.BLACK, true, new int[]{0, 2, 3, 4, 5, 6});
                }

                for (int r = 0; r < stage3Weighted.size(); r++) {
                    MatrixRow mr = stage3Weighted.get(r);
                    String[] vals = new String[7];
                    vals[0] = mr.alternativeCode();
                    vals[1] = mr.employeeName();
                    for (int j = 0; j < 5; j++) vals[j + 2] = fmt(mr.values()[j], 3);
                    boolean isA0 = "A0".equals(mr.alternativeCode());
                    Color bg = isA0 ? OPTIMUM_BG : (r % 2 == 0 ? Color.WHITE : ALT_ROW_BG);
                    drawTableRow(vals, matrixWidths, ROW_HEIGHT, bg, Color.BLACK, isA0, new int[]{0, 2, 3, 4, 5, 6});
                }
                y -= 16f;
            }

            // Nilai Fungsi Optimalitas (Si) dan Nilai Utilitas (Ki = Si / S0)
            if (stage4Ordered != null && !stage4Ordered.isEmpty()) {
                float estHeight = HEADER_HEIGHT + (stage4Ordered.size() + 2) * ROW_HEIGHT + 30f;
                ensureSpace(Math.min(estHeight, 260f));
                drawSectionTitle("TAHAP 4. Nilai Fungsi Optimalitas (Si) dan Nilai Utilitas (Ki = Si / S0)");

                float[] s4Widths = {65f, usableWidth - 65f - 105f - 105f - 95f - 75f, 105f, 105f, 95f, 75f};
                String[] s4Headers = {"Kode", "Nama Pegawai", "Si (6 desimal)", "Ki (6 desimal)", "Ki (4 desimal)", "Ranking"};
                drawTableRow(s4Headers, s4Widths, HEADER_HEIGHT, DARK_HEADER, Color.WHITE, true, new int[]{0, 2, 3, 4, 5});

                if (s0 > 0) {
                    String[] a0Row = {"A0", "Nilai Optimum (S0)", fmt(s0, 6), "-", "-", "-"};
                    drawTableRow(a0Row, s4Widths, ROW_HEIGHT, OPTIMUM_BG, Color.BLACK, true, new int[]{0, 2, 3, 4, 5});
                }

                for (int r = 0; r < stage4Ordered.size(); r++) {
                    ArasResult res = stage4Ordered.get(r);
                    String[] vals = {
                            res.getEmployeeCode(),
                            res.getEmployeeName(),
                            fmt(res.getSi(), 6),
                            fmt(res.getKi(), 6),
                            fmt(ArasCalculationService.round4(res.getKi()), 4),
                            String.valueOf(res.getRanking())
                    };
                    Color bg = r % 2 == 0 ? Color.WHITE : ALT_ROW_BG;
                    drawTableRow(vals, s4Widths, ROW_HEIGHT, bg, Color.BLACK, false, new int[]{0, 2, 3, 4, 5});
                }
                y -= 16f;
            }

            // Perangkingan dan Keterangan
            float estS5 = HEADER_HEIGHT + (sortedResults.size() + 1) * ROW_HEIGHT + 140f;
            ensureSpace(Math.min(estS5, 320f));
            drawSectionTitle("TAHAP 5. Perankingan Akhir, Klasifikasi, dan Kesimpulan");

            float[] s5Widths = {62f, 62f, usableWidth - 62f - 62f - 95f - 95f - 135f, 95f, 95f, 135f};
            String[] s5Headers = {"Peringkat", "Kode", "Nama Pegawai", "Nilai Si", "Nilai Ki", "Keterangan"};
            drawTableRow(s5Headers, s5Widths, HEADER_HEIGHT, PRIMARY, Color.WHITE, true, new int[]{0, 1, 3, 4, 5});

            for (int r = 0; r < sortedResults.size(); r++) {
                ArasResult res = sortedResults.get(r);
                String[] vals = {
                        String.valueOf(res.getRanking()),
                        res.getEmployeeCode(),
                        res.getEmployeeName(),
                        fmt(res.getSi(), 4),
                        fmt(ArasCalculationService.round4(res.getKi()), 4),
                        ArasCalculationService.classify(res.getKi())
                };
                Color bg = r == 0 ? OPTIMUM_BG : (r % 2 == 0 ? Color.WHITE : ALT_ROW_BG);
                drawTableRow(vals, s5Widths, ROW_HEIGHT, bg, Color.BLACK, r == 0, new int[]{0, 1, 3, 4, 5});
            }
            y -= 18f;
            ensureSpace(95f);
            drawConclusionBox(sortedResults, usableWidth);

            closeCurrentStream();
            addPageNumbers();

            document.save(file);
        } finally {
            closeCurrentStream();
            document.close();
        }
    }

    private void drawReportBanner(String periodName, String infoLine) throws Exception {
        float bannerH = 54f;
        content.setNonStrokingColor(DARK_HEADER);
        content.addRect(MARGIN, y - bannerH, pageWidth - (2 * MARGIN), bannerH);
        content.fill();

        content.setNonStrokingColor(PRIMARY);
        content.addRect(MARGIN, y - bannerH, pageWidth - (2 * MARGIN), 4f);
        content.fill();

        content.beginText();
        content.setFont(PDType1Font.HELVETICA_BOLD, 13);
        content.setNonStrokingColor(Color.WHITE);
        content.newLineAtOffset(MARGIN + 12f, y - 22f);
        content.showText(sanitize("LAPORAN PERHITUNGAN METODE ARAS - KELURAHAN MUNJULJAYA PURWAKARTA"));
        content.endText();

        content.beginText();
        content.setFont(PDType1Font.HELVETICA, 9);
        content.setNonStrokingColor(new Color(226, 232, 240));
        content.newLineAtOffset(MARGIN + 12f, y - 39f);
        String meta = "Periode Penilaian: " + periodName + (infoLine != null && !infoLine.isBlank() ? "   |   " + infoLine : "");
        content.showText(fitText(sanitize(meta), pageWidth - (2 * MARGIN) - 24f, PDType1Font.HELVETICA, 9));
        content.endText();

        y -= bannerH + 16f;
    }

    private void drawSectionTitle(String text) throws Exception {
        ensureSpace(HEADER_HEIGHT + ROW_HEIGHT + 22f);
        content.beginText();
        content.setFont(PDType1Font.HELVETICA_BOLD, 10.5f);
        content.setNonStrokingColor(DARK_HEADER);
        content.newLineAtOffset(MARGIN, y - 11f);
        content.showText(sanitize(text));
        content.endText();
        y -= 17f;
    }

    private void drawTableRow(
            String[] values,
            float[] widths,
            float height,
            Color bgColor,
            Color textColor,
            boolean bold,
            int[] centeredCols
    ) throws Exception {
        ensureSpace(height + 6f);

        float x = MARGIN;
        PDType1Font font = bold ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA;
        float fontSize = 8.5f;

        for (int i = 0; i < values.length; i++) {
            content.setNonStrokingColor(bgColor);
            content.addRect(x, y - height, widths[i], height);
            content.fill();

            content.setStrokingColor(BORDER_COLOR);
            content.setLineWidth(0.5f);
            content.addRect(x, y - height, widths[i], height);
            content.stroke();

            String clean = fitText(sanitize(values[i] == null ? "" : values[i]), widths[i] - 8f, font, fontSize);
            float textWidth = font.getStringWidth(clean) / 1000f * fontSize;
            float textX = isCentered(i, centeredCols) ? x + (widths[i] - textWidth) / 2f : x + 5f;
            float textY = y - (height / 2f) - (fontSize / 3f);

            content.beginText();
            content.setFont(font, fontSize);
            content.setNonStrokingColor(textColor);
            content.newLineAtOffset(textX, textY);
            content.showText(clean);
            content.endText();

            x += widths[i];
        }

        y -= height;
    }

    private void drawConclusionBox(List<ArasResult> sortedResults, float width) throws Exception {
        ArasResult best = sortedResults.get(0);
        ArasResult last = sortedResults.get(sortedResults.size() - 1);

        List<String> lines = new ArrayList<>();
        lines.add(String.format(
                Locale.US,
                "Pegawai dengan kinerja terbaik adalah %s (%s) dengan nilai Ki %.4f (%s).",
                best.getEmployeeCode(), best.getEmployeeName(),
                ArasCalculationService.round4(best.getKi()),
                ArasCalculationService.classify(best.getKi())
        ));
        if (sortedResults.size() >= 3) {
            ArasResult second = sortedResults.get(1);
            ArasResult third = sortedResults.get(2);
            lines.add(String.format(
                    Locale.US,
                    "Peringkat kedua: %s (%s, Ki %.4f, %s). Peringkat ketiga: %s (%s, Ki %.4f, %s).",
                    second.getEmployeeCode(), second.getEmployeeName(),
                    ArasCalculationService.round4(second.getKi()), ArasCalculationService.classify(second.getKi()),
                    third.getEmployeeCode(), third.getEmployeeName(),
                    ArasCalculationService.round4(third.getKi()), ArasCalculationService.classify(third.getKi())
            ));
        }
        lines.add(String.format(
                Locale.US,
                "Peringkat terakhir: %s (%s) dengan nilai Ki %.4f (%s), dapat menjadi prioritas pembinaan.",
                last.getEmployeeCode(), last.getEmployeeName(),
                ArasCalculationService.round4(last.getKi()),
                ArasCalculationService.classify(last.getKi())
        ));
        lines.add("Rentang klasifikasi Ki (dibulatkan 4 desimal): >= 0.90 Sangat Baik | >= 0.80 Baik | >= 0.70 Cukup Baik | >= 0.50 Tidak Baik | < 0.50 Sangat Tidak Baik.");

        List<String> wrapped = new ArrayList<>();
        for (String line : lines) {
            wrapped.addAll(wrapText(sanitize(line), width - 24f, PDType1Font.HELVETICA, 8.5f));
        }

        float boxHeight = 28f + wrapped.size() * 13f;
        ensureSpace(boxHeight + 10f);

        content.setNonStrokingColor(OPTIMUM_BG);
        content.addRect(MARGIN, y - boxHeight, width, boxHeight);
        content.fill();

        content.setStrokingColor(PRIMARY);
        content.setLineWidth(1f);
        content.addRect(MARGIN, y - boxHeight, width, boxHeight);
        content.stroke();

        content.beginText();
        content.setFont(PDType1Font.HELVETICA_BOLD, 9.5f);
        content.setNonStrokingColor(DARK_HEADER);
        content.newLineAtOffset(MARGIN + 12f, y - 16f);
        content.showText("KESIMPULAN");
        content.endText();

        float lineY = y - 31f;
        for (String line : wrapped) {
            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 8.5f);
            content.setNonStrokingColor(Color.BLACK);
            content.newLineAtOffset(MARGIN + 12f, lineY);
            content.showText(line);
            content.endText();
            lineY -= 13f;
        }
        y -= boxHeight + 10f;
    }

    private void addPageNumbers() throws Exception {
        int total = document.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            PDPage page = document.getPage(i);
            float pw = page.getMediaBox().getWidth();
            try (PDPageContentStream footer = new PDPageContentStream(
                    document, page, PDPageContentStream.AppendMode.APPEND, true, true
            )) {
                String text = "Halaman " + (i + 1) + " dari " + total;
                float fontSize = 8f;
                float tw = PDType1Font.HELVETICA.getStringWidth(text) / 1000f * fontSize;
                footer.beginText();
                footer.setFont(PDType1Font.HELVETICA, fontSize);
                footer.setNonStrokingColor(Color.GRAY);
                footer.newLineAtOffset(pw - MARGIN - tw, 18f);
                footer.showText(text);
                footer.endText();
            }
        }
    }

    private void ensureSpace(float neededHeight) throws Exception {
        if (y - neededHeight < 34f) {
            newPage();
        }
    }

    private void newPage() throws Exception {
        closeCurrentStream();
        currentPage = new PDPage(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
        document.addPage(currentPage);
        pageWidth = currentPage.getMediaBox().getWidth();
        pageHeight = currentPage.getMediaBox().getHeight();
        content = new PDPageContentStream(document, currentPage);
        y = pageHeight - MARGIN;
    }

    private void closeCurrentStream() throws Exception {
        if (content != null) {
            content.close();
            content = null;
        }
    }

    private boolean isCentered(int col, int[] centeredCols) {
        for (int c : centeredCols) {
            if (c == col) return true;
        }
        return false;
    }

    private String fmt(double value, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", value);
    }

    private String sanitize(String text) {
        if (text == null) return "";
        return text
                .replace("\u00F7", "/")
                .replace("\u00D7", "x")
                .replace("\u2264", "<=")
                .replace("\u2265", ">=")
                .replace("\u2013", "-")
                .replace("\u2014", "-")
                .replace("\u2192", "->")
                .replaceAll("[^\\x20-\\x7E]", " ");
    }

    private String fitText(String text, float maxWidth, PDType1Font font, float fontSize) throws Exception {
        float width = font.getStringWidth(text) / 1000f * fontSize;
        if (width <= maxWidth) return text;
        String result = text;
        while (result.length() > 3) {
            result = result.substring(0, result.length() - 1);
            if (font.getStringWidth(result + "...") / 1000f * fontSize <= maxWidth) {
                return result + "...";
            }
        }
        return result;
    }

    private List<String> wrapText(String text, float maxWidth, PDType1Font font, float fontSize) throws Exception {
        List<String> lines = new ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000f * fontSize <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }
}
