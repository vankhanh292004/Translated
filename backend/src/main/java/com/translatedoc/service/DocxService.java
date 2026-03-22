package com.translatedoc.service;

import com.translatedoc.dto.ExtractedContent;
import com.translatedoc.dto.ExtractedContent.Paragraph;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Xử lý file Word (.docx) bằng Apache POI.
 * - Đọc từng đoạn văn, giữ thông tin định dạng (bold, italic, fontSize).
 * - Ghi lại file mới với nội dung đã dịch, giữ nguyên định dạng.
 */
@Service
public class DocxService {

    /**
     * Trích xuất văn bản từ file .docx
     */
    public ExtractedContent extractText(InputStream inputStream) throws IOException {
        List<Paragraph> paragraphs = new ArrayList<>();

        try (XWPFDocument doc = new XWPFDocument(inputStream)) {
            for (XWPFParagraph para : doc.getParagraphs()) {
                String text = para.getText();
                if (text == null || text.isBlank()) {
                    // Giữ đoạn trống để bảo toàn bố cục
                    paragraphs.add(new Paragraph("", false, false, 12));
                    continue;
                }

                // Lấy định dạng từ run đầu tiên
                boolean bold = false;
                boolean italic = false;
                int fontSize = 12;

                List<XWPFRun> runs = para.getRuns();
                if (!runs.isEmpty()) {
                    XWPFRun firstRun = runs.get(0);
                    bold = firstRun.isBold();
                    italic = firstRun.isItalic();
                    if (firstRun.getFontSizeAsDouble() != null) {
                        fontSize = firstRun.getFontSizeAsDouble().intValue();
                    }
                }

                paragraphs.add(new Paragraph(text, bold, italic, fontSize));
            }
        }

        return new ExtractedContent(paragraphs, "docx");
    }

    /**
     * Tạo file .docx mới với nội dung đã dịch, giữ nguyên định dạng.
     */
    public void rebuildFile(ExtractedContent original, List<String> translatedTexts, OutputStream outputStream) throws IOException {
        try (XWPFDocument doc = new XWPFDocument()) {
            for (int i = 0; i < original.paragraphs().size(); i++) {
                Paragraph origPara = original.paragraphs().get(i);
                String translatedText = (i < translatedTexts.size()) ? translatedTexts.get(i) : origPara.text();

                XWPFParagraph newPara = doc.createParagraph();
                XWPFRun run = newPara.createRun();
                run.setText(translatedText);
                run.setBold(origPara.bold());
                run.setItalic(origPara.italic());
                run.setFontSize(origPara.fontSize());
            }
            doc.write(outputStream);
        }
    }
}
