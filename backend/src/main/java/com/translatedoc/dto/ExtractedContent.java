package com.translatedoc.dto;

/**
 * Kết quả trích xuất văn bản từ file.
 * Lưu cấu trúc đoạn văn để giữ nguyên định dạng khi rebuild.
 */
public record ExtractedContent(
        /** Danh sách các đoạn văn bản */
        java.util.List<Paragraph> paragraphs,
        /** Loại file gốc */
        String fileType
) {
    public record Paragraph(
            String text,
            boolean bold,
            boolean italic,
            int fontSize
    ) {}
}
