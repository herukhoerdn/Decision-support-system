package org.spkaras.service;

import org.spkaras.model.ArasResult;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Color;
import java.io.File;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ArasPdfExporter {

    private static final float MARGIN = 40;
    private static final float ROW_HEIGHT = 25;

    public void export(
            List<ArasResult> results,
            String periodName,
            File file
    ) throws Exception {

        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException(
                    "Data hasil ARAS kosong."
            );
        }

        List<ArasResult> sortedResults = results.stream()
                .sorted(Comparator.comparingInt(
                        ArasResult::getRanking
                ))
                .toList();

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(
                    new PDRectangle(
                            PDRectangle.A4.getHeight(),
                            PDRectangle.A4.getWidth()
                    )
            );

            document.addPage(page);

            try (PDPageContentStream content =
                         new PDPageContentStream(document, page)) {

                float pageWidth = page.getMediaBox().getWidth();
                float y = 540;

                // Judul laporan
                drawText(
                        content,
                        "LAPORAN HASIL PERHITUNGAN ARAS",
                        MARGIN,
                        y,
                        16,
                        PDType1Font.HELVETICA_BOLD
                );

                y -= 25;

                drawText(
                        content,
                        "Periode Penilaian: " + periodName,
                        MARGIN,
                        y,
                        11,
                        PDType1Font.HELVETICA
                );

                y -= 35;

                // Lebar kolom tabel
                float[] widths = {
                        35, 60, 260, 85, 85, 75, 120
                };

                String[] headers = {
                        "No",
                        "Kode",
                        "Nama Pegawai",
                        "Nilai Si",
                        "Nilai Ki",
                        "Peringkat",
                        "Keterangan"
                };

                float tableWidth = 0;
                for (float width : widths) {
                    tableWidth += width;
                }

                float startX = (pageWidth - tableWidth) / 2;

                // Header tabel
                drawRow(
                        content,
                        headers,
                        widths,
                        startX,
                        y,
                        ROW_HEIGHT,
                        true
                );

                y -= ROW_HEIGHT;

                // Isi tabel
                int no = 1;

                for (ArasResult result : sortedResults) {

                    String[] values = {
                            String.valueOf(no++),
                            result.getEmployeeCode(),
                            result.getEmployeeName(),
                            format(result.getSi()),
                            format(result.getKi()),
                            String.valueOf(result.getRanking()),
                            getKeterangan(result.getKi())
                    };

                    drawRow(
                            content,
                            values,
                            widths,
                            startX,
                            y,
                            ROW_HEIGHT,
                            false
                    );

                    y -= ROW_HEIGHT;
                }

                // Kesimpulan
                y -= 35;

                addConclusion(
                        content,
                        sortedResults,
                        MARGIN,
                        y
                );
            }

            document.save(file);
        }
    }

    private void drawRow(
            PDPageContentStream content,
            String[] values,
            float[] widths,
            float startX,
            float y,
            float height,
            boolean header
    ) throws Exception {

        float x = startX;

        for (int i = 0; i < values.length; i++) {

            // Warna latar
            if (header) {
                content.setNonStrokingColor(
                        new Color(40, 70, 110)
                );
                content.addRect(
                        x, y - height, widths[i], height
                );
                content.fill();
            }

            // Garis tabel
            content.setStrokingColor(Color.GRAY);
            content.addRect(
                    x, y - height, widths[i], height
            );
            content.stroke();

            // Teks
            content.beginText();

            content.setFont(
                    header
                            ? PDType1Font.HELVETICA_BOLD
                            : PDType1Font.HELVETICA,
                    header ? 9 : 9
            );

            if (header) {
                content.setNonStrokingColor(Color.WHITE);
            } else {
                content.setNonStrokingColor(Color.BLACK);
            }

            float textWidth = PDType1Font.HELVETICA
                    .getStringWidth(values[i]) / 1000 * 9;

            float textX = x + 5;

            if (!header && i >= 3 && i <= 5) {
                textX = x + (widths[i] - textWidth) / 2;
            }

            content.newLineAtOffset(
                    textX,
                    y - 16
            );

            content.showText(
                    fitText(values[i], widths[i] - 10, 9)
            );

            content.endText();

            x += widths[i];
        }
    }

    private void addConclusion(
            PDPageContentStream content,
            List<ArasResult> results,
            float x,
            float y
    ) throws Exception {

        ArasResult best = results.get(0);
        ArasResult second = results.size() > 1
                ? results.get(1) : null;
        ArasResult third = results.size() > 2
                ? results.get(2) : null;
        ArasResult last = results.get(results.size() - 1);

        drawText(
                content,
                "KESIMPULAN",
                x,
                y,
                12,
                PDType1Font.HELVETICA_BOLD
        );

        y -= 22;

        drawText(
                content,
                "Pegawai dengan kinerja terbaik adalah "
                        + best.getEmployeeCode()
                        + " (" + best.getEmployeeName() + ")"
                        + " dengan nilai Ki "
                        + format(best.getKi())
                        + " dan keterangan "
                        + getKeterangan(best.getKi()) + ".",
                x,
                y,
                9,
                PDType1Font.HELVETICA
        );

        y -= 18;

        if (second != null) {
            drawText(
                    content,
                    "Peringkat kedua: "
                            + second.getEmployeeCode()
                            + " (" + second.getEmployeeName() + "), Ki "
                            + format(second.getKi()) + ".",
                    x,
                    y,
                    9,
                    PDType1Font.HELVETICA
            );

            y -= 18;
        }

        if (third != null) {
            drawText(
                    content,
                    "Peringkat ketiga: "
                            + third.getEmployeeCode()
                            + " (" + third.getEmployeeName() + "), Ki "
                            + format(third.getKi()) + ".",
                    x,
                    y,
                    9,
                    PDType1Font.HELVETICA
            );

            y -= 18;
        }

        drawText(
                content,
                "Pegawai dengan peringkat terakhir adalah "
                        + last.getEmployeeCode()
                        + " (" + last.getEmployeeName() + ")"
                        + " dengan nilai Ki "
                        + format(last.getKi())
                        + ", sehingga dapat menjadi prioritas pembinaan.",
                x,
                y,
                9,
                PDType1Font.HELVETICA
        );
    }

    private void drawText(
            PDPageContentStream content,
            String text,
            float x,
            float y,
            int size,
            PDType1Font font
    ) throws Exception {

        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(Color.BLACK);
        content.newLineAtOffset(x, y);
        content.showText(text);
        content.endText();
    }

    private String getKeterangan(double ki) {
        double roundedKi = Math.round(ki * 10000.0) / 10000.0;

        if (roundedKi >= 0.90) {
            return "Sangat Baik";
        } else if (roundedKi >= 0.80) {
            return "Baik";
        } else if (roundedKi >= 0.70) {
            return "Cukup Baik";
        } else if (roundedKi >= 0.50) {
            return "Tidak Baik";
        } else {
            return "Sangat Tidak Baik";
        }
    }

    private String format(double value) {
        return String.format(
                Locale.US,
                "%.4f",
                value
        );
    }

    private String fitText(
            String text,
            float maxWidth,
            int fontSize
    ) throws Exception {

        String result = text;
        float width = PDType1Font.HELVETICA
                .getStringWidth(result) / 1000 * fontSize;

        while (width > maxWidth && result.length() > 3) {
            result = result.substring(0, result.length() - 1);
            width = PDType1Font.HELVETICA
                    .getStringWidth(result + "...") / 1000 * fontSize;
        }

        return result.equals(text) ? result : result + "...";
    }
}
