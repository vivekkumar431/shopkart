
package com.shopkart.service;

import org.springframework.stereotype.Service;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ReportExportService {

    private static final int PDF_LINES_PER_PAGE = 45;

    private static final float PDF_FONT_SIZE = 10;

    private static final float PDF_LINE_HEIGHT = 16;

    private static final float PDF_MARGIN = 40;

    private static final int EXCEL_MAX_COLUMN_WIDTH = 15000;


    // =====================================================
    // 1. EXTRACT REPORT HEADERS
    // =====================================================

    private List<String> headers(
            List<Map<String, Object>> rows
    ) {

        return rows.isEmpty()
                ? List.of("message")
                : new ArrayList<>(rows.get(0).keySet());
    }


    // =====================================================
    // 2. SAFE SPREADSHEET VALUE
    // =====================================================

    private String safeValue(Object value) {

        if (value == null) {
            return "";
        }

        String text = value.toString();

        // Prevent spreadsheet formula injection.
        if (!(value instanceof Number)
                && (
                    text.stripLeading()
                        .matches("(?s)^[=+@\\-].*")
                    || text.matches("(?s)^[\\t\\r\\n].*")
                )) {

            return "'" + text;
        }

        return text;
    }


    // =====================================================
    // 3. CSV REPORT EXPORT
    // =====================================================

    public byte[] csv(
            List<Map<String, Object>> rows
    ) throws IOException {

        StringWriter writer = new StringWriter();

        List<String> headers = headers(rows);

        try (
                CSVPrinter printer = new CSVPrinter(
                        writer,
                        CSVFormat.DEFAULT
                )
        ) {

            // Write column headings.
            printer.printRecord(headers);

            // Handle empty reports.
            if (rows.isEmpty()) {

                printer.printRecord(
                        "No records found"
                );

            } else {

                // Write report data.
                for (Map<String, Object> row : rows) {

                    List<String> values = headers.stream()

                            .map(key ->
                                    safeValue(row.get(key))
                            )

                            .toList();

                    printer.printRecord(values);
                }
            }
        }

        return writer.toString()
                .getBytes(StandardCharsets.UTF_8);
    }


    // =====================================================
    // 4. EXCEL REPORT EXPORT
    // =====================================================

    public byte[] excel(
            List<Map<String, Object>> rows
    ) throws IOException {

        try (
                Workbook workbook = new XSSFWorkbook();

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            // Create worksheet.
            Sheet sheet = workbook.createSheet("Report");

            List<String> headers = headers(rows);


            // ---------------------------------------------
            // HEADER FONT AND STYLE
            // ---------------------------------------------

            Font font = workbook.createFont();

            font.setBold(true);

            CellStyle style = workbook.createCellStyle();

            style.setFont(font);


            // ---------------------------------------------
            // CREATE HEADER ROW
            // ---------------------------------------------

            Row heading = sheet.createRow(0);

            for (int i = 0; i < headers.size(); i++) {

                Cell cell = heading.createCell(i);

                cell.setCellValue(headers.get(i));

                cell.setCellStyle(style);
            }


            // ---------------------------------------------
            // WRITE REPORT DATA
            // ---------------------------------------------

            if (rows.isEmpty()) {

                Row row = sheet.createRow(1);

                row.createCell(0)
                        .setCellValue("No records found");

            } else {

                int index = 1;

                for (Map<String, Object> item : rows) {

                    Row row = sheet.createRow(index++);

                    for (int i = 0; i < headers.size(); i++) {

                        Object value = item.get(
                                headers.get(i)
                        );

                        // Store as text to preserve exact
                        // financial decimal representation.
                        row.createCell(i)
                                .setCellValue(
                                        safeValue(value)
                                );
                    }
                }
            }


            // ---------------------------------------------
            // FREEZE HEADER ROW
            // ---------------------------------------------

            sheet.createFreezePane(0, 1);


            // ---------------------------------------------
            // AUTO SIZE COLUMNS
            // ---------------------------------------------

            for (int i = 0; i < headers.size(); i++) {

                sheet.autoSizeColumn(i);

                sheet.setColumnWidth(
                        i,
                        Math.min(
                                sheet.getColumnWidth(i),
                                EXCEL_MAX_COLUMN_WIDTH
                        )
                );
            }


            // ---------------------------------------------
            // GENERATE EXCEL FILE
            // ---------------------------------------------

            workbook.write(output);

            return output.toByteArray();
        }
    }


    // =====================================================
    // 5. PDF TEXT SANITIZATION
    // =====================================================

    private String pdfText(Object value) {

        if (value == null) {
            return "";
        }

        return value.toString()
                .replaceAll("[^\\x20-\\x7E]", "?");
    }


    // =====================================================
    // 6. PDF TEXT WRAPPING
    // =====================================================

    private void addWrappedLine(
            List<String> lines,
            String text,
            PDType1Font font,
            float maxWidth
    ) throws IOException {

        String safeText = pdfText(text);

        if (safeText.isEmpty()) {

            lines.add("");

            return;
        }

        StringBuilder currentLine = new StringBuilder();

        for (int i = 0; i < safeText.length(); i++) {

            char character = safeText.charAt(i);

            String candidate =
                    currentLine.toString() + character;

            float width =
                    font.getStringWidth(candidate)
                            / 1000f
                            * PDF_FONT_SIZE;

            if (width > maxWidth
                    && !currentLine.isEmpty()) {

                lines.add(currentLine.toString());

                currentLine.setLength(0);
            }

            currentLine.append(character);
        }

        if (!currentLine.isEmpty()) {

            lines.add(currentLine.toString());
        }
    }


    // =====================================================
    // 7. PDF REPORT EXPORT
    // =====================================================

    public byte[] pdf(
            String title,
            List<Map<String, Object>> rows
    ) throws IOException {

        try (
                PDDocument document = new PDDocument();

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            // ---------------------------------------------
            // CONFIGURE PDF FONT
            // ---------------------------------------------

            PDType1Font font = new PDType1Font(
                    Standard14Fonts.FontName.HELVETICA
            );

            float maxWidth =
                    PDRectangle.A4.getWidth()
                            - (PDF_MARGIN * 2);


            // ---------------------------------------------
            // PREPARE REPORT CONTENT
            // ---------------------------------------------

            List<String> lines = new ArrayList<>();

            addWrappedLine(
                    lines,
                    title == null ? "Report" : title,
                    font,
                    maxWidth
            );

            lines.add("ShopKart Business Report");

            lines.add("");

            if (rows.isEmpty()) {

                lines.add("No records found");

            } else {

                for (Map<String, Object> row : rows) {

                    for (
                            Map.Entry<String, Object> entry
                            : row.entrySet()
                    ) {

                        String line =
                                entry.getKey()
                                + ": "
                                + pdfText(entry.getValue());

                        addWrappedLine(
                                lines,
                                line,
                                font,
                                maxWidth
                        );
                    }

                    lines.add(
                            "--------------------------------"
                    );
                }
            }


            // ---------------------------------------------
            // GENERATE PDF PAGES
            // ---------------------------------------------

            for (
                    int start = 0;
                    start < lines.size();
                    start += PDF_LINES_PER_PAGE
            ) {

                PDPage page = new PDPage(
                        PDRectangle.A4
                );

                document.addPage(page);

                try (
                        PDPageContentStream content =
                                new PDPageContentStream(
                                        document,
                                        page
                                )
                ) {

                    content.beginText();

                    content.setFont(
                            font,
                            PDF_FONT_SIZE
                    );

                    content.setLeading(
                            PDF_LINE_HEIGHT
                    );

                    content.newLineAtOffset(
                            PDF_MARGIN,
                            page.getMediaBox().getHeight()
                                    - PDF_MARGIN
                    );

                    int end = Math.min(
                            start + PDF_LINES_PER_PAGE,
                            lines.size()
                    );

                    for (int i = start; i < end; i++) {

                        content.showText(lines.get(i));

                        content.newLine();
                    }

                    content.endText();
                }
            }


            // ---------------------------------------------
            // SAVE PDF DOCUMENT
            // ---------------------------------------------

            document.save(output);

            return output.toByteArray();
        }
    }
}
