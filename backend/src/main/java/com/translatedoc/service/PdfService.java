package com.translatedoc.service;

import com.translatedoc.dto.ExtractedContent;
import com.translatedoc.dto.ExtractedContent.Paragraph;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.*;

/**
 * Xử lý file PDF bằng Apache PDFBox — giữ nguyên bố cục gốc.
 * Smart line grouping: gộp các từ trên cùng dòng, tách cột khác nhau.
 */
@Service
public class PdfService {

    private static final Logger log = LoggerFactory.getLogger(PdfService.class);

    // Ngưỡng khoảng cách Y để coi là cùng dòng (pixels)
    private static final float Y_TOLERANCE = 3f;
    // Ngưỡng gap ngang để tách cột (nhân với chiều cao chữ)
    private static final float COLUMN_GAP_FACTOR = 3f;

    /** Một logical line (có thể gộp từ nhiều text blocks) */
    public record TextLine(String text, float x, float y, float width, float height, float fontSize, int pageIndex) {}

    /** Kết quả trích xuất PDF */
    public record PdfExtraction(ExtractedContent content, List<TextLine> lines) {}

    public ExtractedContent extractText(InputStream inputStream) throws IOException {
        return extractTextWithPositions(inputStream).content();
    }

    public PdfExtraction extractTextWithPositions(InputStream inputStream) throws IOException {
        byte[] bytes = inputStream.readAllBytes();

        List<TextLine> lines;
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PositionalTextStripper stripper = new PositionalTextStripper();
            stripper.getText(doc);

            List<RawBlock> rawBlocks = new ArrayList<>();
            for (var b : stripper.getBlocks()) {
                if (!b.text().isBlank()) {
                    rawBlocks.add(new RawBlock(b.text(), b.x(), b.y(), b.width(), b.height(), b.fontSize(), b.pageIndex()));
                }
            }

            // Smart grouping: gộp blocks trên cùng dòng, tách cột
            lines = groupIntoLogicalLines(rawBlocks);
        }

        List<Paragraph> paragraphs = lines.stream()
                .map(l -> new Paragraph(l.text(), false, false, (int) l.fontSize()))
                .toList();

        log.info("Extracted {} raw blocks -> {} logical lines from PDF", paragraphs.size(), lines.size());
        return new PdfExtraction(new ExtractedContent(paragraphs, "pdf"), lines);
    }

    /** Raw text block từ PDFTextStripper writeString */
    private record RawBlock(String text, float x, float y, float width, float height, float fontSize, int pageIndex) {}

    /**
     * Gộp các RawBlock thành logical lines:
     * 1. Nhóm theo pageIndex + approximate Y (cùng dòng)
     * 2. Trong mỗi nhóm Y, sắp xếp theo X, tách thành cột nếu gap > threshold
     * 3. Mỗi sub-group = 1 TextLine với text nối lại
     */
    private List<TextLine> groupIntoLogicalLines(List<RawBlock> blocks) {
        if (blocks.isEmpty()) return List.of();

        // Nhóm theo pageIndex
        Map<Integer, List<RawBlock>> byPage = new LinkedHashMap<>();
        for (RawBlock b : blocks) {
            byPage.computeIfAbsent(b.pageIndex(), k -> new ArrayList<>()).add(b);
        }

        List<TextLine> result = new ArrayList<>();

        for (var entry : byPage.entrySet()) {
            int pageIndex = entry.getKey();
            List<RawBlock> pageBlocks = entry.getValue();

            // Sắp xếp theo Y rồi X
            pageBlocks.sort(Comparator.comparingDouble((RawBlock b) -> b.y()).thenComparingDouble(b -> b.x()));

            // Nhóm theo Y (tolerance)
            List<List<RawBlock>> yGroups = new ArrayList<>();
            List<RawBlock> currentYGroup = new ArrayList<>();
            float currentY = Float.MIN_VALUE;

            for (RawBlock b : pageBlocks) {
                if (currentYGroup.isEmpty() || Math.abs(b.y() - currentY) <= Y_TOLERANCE) {
                    currentYGroup.add(b);
                    if (currentYGroup.size() == 1) currentY = b.y();
                } else {
                    yGroups.add(currentYGroup);
                    currentYGroup = new ArrayList<>();
                    currentYGroup.add(b);
                    currentY = b.y();
                }
            }
            if (!currentYGroup.isEmpty()) yGroups.add(currentYGroup);

            // Trong mỗi Y group, tách theo khoảng cách ngang (column detection)
            for (List<RawBlock> yGroup : yGroups) {
                yGroup.sort(Comparator.comparingDouble(b -> b.x()));

                List<List<RawBlock>> columns = new ArrayList<>();
                List<RawBlock> currentCol = new ArrayList<>();
                currentCol.add(yGroup.get(0));

                for (int i = 1; i < yGroup.size(); i++) {
                    RawBlock prev = yGroup.get(i - 1);
                    RawBlock curr = yGroup.get(i);

                    float gap = curr.x() - (prev.x() + prev.width());
                    float threshold = prev.height() * COLUMN_GAP_FACTOR;

                    if (gap > threshold) {
                        // Khoảng cách lớn → cột mới
                        columns.add(currentCol);
                        currentCol = new ArrayList<>();
                    }
                    currentCol.add(curr);
                }
                columns.add(currentCol);

                // Mỗi column group → 1 TextLine
                for (List<RawBlock> col : columns) {
                    StringBuilder text = new StringBuilder();
                    float minX = Float.MAX_VALUE;
                    float minY = Float.MAX_VALUE;
                    float maxRight = Float.MIN_VALUE;
                    float maxHeight = 0;
                    float totalFontSize = 0;

                    for (RawBlock b : col) {
                        if (!text.isEmpty()) text.append(" ");
                        text.append(b.text());
                        minX = Math.min(minX, b.x());
                        minY = Math.min(minY, b.y());
                        maxRight = Math.max(maxRight, b.x() + b.width());
                        maxHeight = Math.max(maxHeight, b.height());
                        totalFontSize += b.fontSize();
                    }

                    float avgFontSize = totalFontSize / col.size();
                    float totalWidth = maxRight - minX;

                    result.add(new TextLine(
                            text.toString(), minX, minY, Math.max(totalWidth, 1),
                            Math.max(maxHeight, 1), Math.max(avgFontSize, 1), pageIndex));
                }
            }
        }

        return result;
    }

    /**
     * Tạo PDF giữ nguyên bố cục: đè chữ trắng lên gốc, chèn bản dịch vào đúng vị trí.
     */
    public void rebuildFileWithLayout(byte[] originalPdf, List<TextLine> lines,
                                      List<String> translatedTexts, OutputStream outputStream) throws IOException {
        try (PDDocument doc = Loader.loadPDF(originalPdf)) {
            PDFont font = loadUnicodeFont(doc);

            // Nhóm theo trang
            Map<Integer, List<Integer>> lineIndicesByPage = new LinkedHashMap<>();
            for (int i = 0; i < lines.size(); i++) {
                lineIndicesByPage.computeIfAbsent(lines.get(i).pageIndex(), k -> new ArrayList<>()).add(i);
            }

            for (var entry : lineIndicesByPage.entrySet()) {
                int pageIndex = entry.getKey();
                if (pageIndex >= doc.getNumberOfPages()) continue;

                PDPage page = doc.getPage(pageIndex);
                float pageHeight = page.getMediaBox().getHeight();

                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {

                    // === Bước 1: Vẽ hình chữ nhật trắng đè lên TẤT CẢ text gốc ===
                    cs.setNonStrokingColor(1f, 1f, 1f);
                    for (int idx : entry.getValue()) {
                        TextLine line = lines.get(idx);
                        float baseline = pageHeight - line.y();
                        float ascent = line.height() * 0.85f;
                        float descent = line.height() * 0.25f;
                        float padding = 2f;

                        float rectX = line.x() - padding;
                        float rectY = baseline - descent - padding;
                        float rectW = line.width() + padding * 2;
                        float rectH = ascent + descent + padding * 2;

                        cs.addRect(rectX, rectY, rectW, rectH);
                    }
                    cs.fill();

                    // === Bước 2: Chèn text đã dịch ===
                    for (int idx : entry.getValue()) {
                        TextLine line = lines.get(idx);
                        String translated = (idx < translatedTexts.size()) ? translatedTexts.get(idx) : line.text();
                        if (translated == null || translated.isBlank()) continue;

                        String safeText = sanitizeText(translated, font);
                        if (safeText.isEmpty()) continue;

                        float baseline = pageHeight - line.y();
                        float fontSize = Math.max(line.fontSize(), 5);
                        float availableWidth = line.width();

                        // Tính độ rộng text dịch
                        float textWidth;
                        try {
                            textWidth = font.getStringWidth(safeText) / 1000f * fontSize;
                        } catch (Exception e) {
                            textWidth = availableWidth;
                        }

                        // Thu nhỏ font nếu text dịch dài hơn, tối thiểu 40% font gốc
                        float drawFontSize = fontSize;
                        if (textWidth > availableWidth && availableWidth > 0) {
                            drawFontSize = fontSize * availableWidth / textWidth;
                            drawFontSize = Math.max(drawFontSize, fontSize * 0.4f);
                            drawFontSize = Math.max(drawFontSize, 4f);
                        }

                        cs.beginText();
                        cs.setNonStrokingColor(0f, 0f, 0f);
                        cs.setFont(font, drawFontSize);
                        cs.newLineAtOffset(line.x(), baseline);
                        cs.showText(safeText);
                        cs.endText();
                    }
                }
            }

            doc.save(outputStream);
        }
    }

    /**
     * Fallback: tạo PDF mới (khi không có dữ liệu tọa độ).
     */
    public void rebuildFile(ExtractedContent original, List<String> translatedTexts, OutputStream outputStream) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage currentPage = new PDPage(PDRectangle.A4);
            doc.addPage(currentPage);

            PDFont font = loadUnicodeFont(doc);
            float margin = 50;
            float yPosition = PDRectangle.A4.getHeight() - margin;
            float lineHeight = 16;

            PDPageContentStream contentStream = new PDPageContentStream(doc, currentPage);
            contentStream.beginText();
            contentStream.setFont(font, 11);
            contentStream.newLineAtOffset(margin, yPosition);

            for (int i = 0; i < original.paragraphs().size(); i++) {
                String text = (i < translatedTexts.size()) ? translatedTexts.get(i) : original.paragraphs().get(i).text();

                if ("---PAGE_BREAK---".equals(text)) {
                    contentStream.endText();
                    contentStream.close();
                    currentPage = new PDPage(PDRectangle.A4);
                    doc.addPage(currentPage);
                    contentStream = new PDPageContentStream(doc, currentPage);
                    contentStream.beginText();
                    contentStream.setFont(font, 11);
                    yPosition = PDRectangle.A4.getHeight() - margin;
                    contentStream.newLineAtOffset(margin, yPosition);
                    continue;
                }

                if (yPosition - lineHeight < margin) {
                    contentStream.endText();
                    contentStream.close();
                    currentPage = new PDPage(PDRectangle.A4);
                    doc.addPage(currentPage);
                    contentStream = new PDPageContentStream(doc, currentPage);
                    contentStream.beginText();
                    contentStream.setFont(font, 11);
                    yPosition = PDRectangle.A4.getHeight() - margin;
                    contentStream.newLineAtOffset(margin, yPosition);
                }

                if (text != null && !text.isEmpty()) {
                    String safeText = sanitizeText(text, font);
                    if (!safeText.isEmpty()) {
                        contentStream.showText(safeText);
                    }
                }
                contentStream.newLineAtOffset(0, -lineHeight);
                yPosition -= lineHeight;
            }

            contentStream.endText();
            contentStream.close();
            doc.save(outputStream);
        }
    }

    // ===== Private helpers =====

    /** Custom PDFTextStripper: tách text block theo khoảng cách ngang lớn (column splitting) */
    private static class PositionalTextStripper extends PDFTextStripper {
        record TextBlock(String text, float x, float y, float width, float height, float fontSize, int pageIndex) {}

        private final List<TextBlock> blocks = new ArrayList<>();

        PositionalTextStripper() throws IOException {
            super();
            setSortByPosition(true);
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
            if (textPositions == null || textPositions.isEmpty()) return;

            // Tính trung bình chiều rộng ký tự
            float totalCharWidth = 0;
            int charCount = 0;
            for (TextPosition tp : textPositions) {
                if (tp.getWidthDirAdj() > 0) {
                    totalCharWidth += tp.getWidthDirAdj();
                    charCount++;
                }
            }
            float avgCharWidth = charCount > 0 ? totalCharWidth / charCount : 5f;
            // Ngưỡng gap: nếu khoảng cách > 3× trung bình chiều rộng ký tự → tách block
            float gapThreshold = avgCharWidth * 3f;

            // Tìm các điểm split trong textPositions
            List<Integer> splitPoints = new ArrayList<>();
            splitPoints.add(0);
            for (int i = 1; i < textPositions.size(); i++) {
                TextPosition prev = textPositions.get(i - 1);
                TextPosition curr = textPositions.get(i);
                float gap = curr.getXDirAdj() - (prev.getXDirAdj() + prev.getWidthDirAdj());
                if (gap > gapThreshold) {
                    splitPoints.add(i);
                }
            }

            int pageIndex = getCurrentPageNo() - 1;

            // Tạo block cho mỗi segment
            for (int s = 0; s < splitPoints.size(); s++) {
                int start = splitPoints.get(s);
                int end = (s + 1 < splitPoints.size()) ? splitPoints.get(s + 1) : textPositions.size();

                // Xây dựng text cho segment
                StringBuilder segText = new StringBuilder();
                for (int i = start; i < end; i++) {
                    segText.append(textPositions.get(i).getUnicode());
                }
                String trimmed = segText.toString().trim();
                if (trimmed.isEmpty()) continue;

                TextPosition first = textPositions.get(start);
                TextPosition last = textPositions.get(end - 1);

                float x = first.getXDirAdj();
                float y = first.getYDirAdj();
                float width = (last.getXDirAdj() + last.getWidthDirAdj()) - x;
                float height = first.getHeightDir();
                float fontSize = first.getFontSizeInPt();

                blocks.add(new TextBlock(trimmed, x, y, Math.max(width, 1),
                        Math.max(height, 1), Math.max(fontSize, 1), pageIndex));
            }
        }

        List<TextBlock> getBlocks() { return blocks; }
    }

    private PDFont loadUnicodeFont(PDDocument doc) throws IOException {
        try (InputStream fontStream = getClass().getResourceAsStream("/fonts/NotoSans-Regular.ttf")) {
            if (fontStream != null) {
                return PDType0Font.load(doc, fontStream);
            }
        }
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    private String sanitizeText(String text, PDFont font) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            try {
                font.encode(new String(Character.toChars(codePoint)));
                sb.appendCodePoint(codePoint);
            } catch (Exception e) {
                sb.append('?');
            }
            i += Character.charCount(codePoint);
        }
        return sb.toString();
    }
}
