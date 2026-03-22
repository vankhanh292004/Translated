package com.translatedoc.dto;

import java.util.List;

public record TranslateResponse(
        String taskId,
        String status,
        String downloadUrl,
        String originalFileName,
        String translatedFileName,
        String message,
        List<ParagraphPair> paragraphs
) {
    public record ParagraphPair(String original, String translated) {}

    /** Backwards-compatible constructor without paragraphs */
    public TranslateResponse(String taskId, String status, String downloadUrl,
                             String originalFileName, String translatedFileName, String message) {
        this(taskId, status, downloadUrl, originalFileName, translatedFileName, message, null);
    }
}
