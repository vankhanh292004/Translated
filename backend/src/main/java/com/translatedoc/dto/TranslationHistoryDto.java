package com.translatedoc.dto;

import java.time.LocalDateTime;

public record TranslationHistoryDto(
        Long id,
        String taskId,
        String originalFileName,
        String translatedFileName,
        String fileType,
        Long fileSize,
        String sourceLang,
        String targetLang,
        String status,
        String errorMessage,
        String downloadUrl,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        LocalDateTime expiresAt
) {}
