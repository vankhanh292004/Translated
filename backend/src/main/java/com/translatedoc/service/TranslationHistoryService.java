package com.translatedoc.service;

import com.translatedoc.dto.TranslationHistoryDto;
import com.translatedoc.entity.TranslationHistory;
import com.translatedoc.entity.User;
import com.translatedoc.repository.TranslationHistoryRepository;
import com.translatedoc.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class TranslationHistoryService {

    private final TranslationHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public TranslationHistoryService(TranslationHistoryRepository historyRepository, UserRepository userRepository) {
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    /**
     * Create a new history record (processing state).
     */
    public TranslationHistory createRecord(
            User user, String taskId, String originalFileName,
            String fileType, Long fileSize,
            String sourceLang, String targetLang, String uploadPath
    ) {
        TranslationHistory history = new TranslationHistory();
        history.setUser(user);
        history.setTaskId(taskId);
        history.setOriginalFileName(originalFileName);
        history.setFileType(fileType);
        history.setFileSize(fileSize);
        history.setSourceLang(sourceLang);
        history.setTargetLang(targetLang);
        history.setUploadPath(uploadPath);
        return historyRepository.save(history);
    }

    /**
     * Mark as completed.
     */
    public void markCompleted(TranslationHistory history, String translatedFileName, String outputPath, java.time.LocalDateTime expiresAt) {
        history.setStatus(TranslationHistory.Status.COMPLETED);
        history.setTranslatedFileName(translatedFileName);
        history.setOutputPath(outputPath);
        history.setCompletedAt(java.time.LocalDateTime.now());
        history.setExpiresAt(expiresAt);
        historyRepository.save(history);
    }

    /**
     * Mark as failed.
     */
    public void markError(TranslationHistory history, String errorMessage) {
        history.setStatus(TranslationHistory.Status.ERROR);
        history.setErrorMessage(errorMessage);
        historyRepository.save(history);
    }

    /**
     * Get paginated history for a user.
     */
    public Page<TranslationHistoryDto> getUserHistory(Long userId, int page, int size) {
        Page<TranslationHistory> records = historyRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));

        return records.map(this::toDto);
    }

    /**
     * Count today's translations for a user (for rate limit).
     */
    public long countTodayTranslations(Long userId) {
        java.time.LocalDateTime startOfDay = java.time.LocalDate.now().atStartOfDay();
        return historyRepository.countByUserIdSince(userId, startOfDay);
    }

    private TranslationHistoryDto toDto(TranslationHistory h) {
        String downloadUrl = null;
        if (h.getTranslatedFileName() != null && h.getExpiresAt() != null
                && h.getExpiresAt().isAfter(java.time.LocalDateTime.now())) {
            downloadUrl = "/api/download/" + h.getTranslatedFileName();
        }

        return new TranslationHistoryDto(
                h.getId(),
                h.getTaskId(),
                h.getOriginalFileName(),
                h.getTranslatedFileName(),
                h.getFileType(),
                h.getFileSize(),
                h.getSourceLang(),
                h.getTargetLang(),
                h.getStatus().name(),
                h.getErrorMessage(),
                downloadUrl,
                h.getCreatedAt(),
                h.getCompletedAt(),
                h.getExpiresAt()
        );
    }
}
