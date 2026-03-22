package com.translatedoc.service;

import com.translatedoc.entity.TranslationHistory;
import com.translatedoc.repository.TranslationHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cron Job tự động xóa file đã hết hạn.
 * Chạy mỗi giờ, xóa file mà expiresAt < now.
 */
@Service
public class FileCleanupService {

    private static final Logger log = LoggerFactory.getLogger(FileCleanupService.class);

    private final TranslationHistoryRepository historyRepository;

    public FileCleanupService(TranslationHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Scheduled(fixedRate = 3600000) // mỗi 1 giờ
    public void cleanupExpiredFiles() {
        LocalDateTime now = LocalDateTime.now();
        List<TranslationHistory> expired = historyRepository.findByExpiresAtBeforeAndOutputPathIsNotNull(now);

        if (expired.isEmpty()) {
            return;
        }

        log.info("Cleanup: found {} expired translation(s)", expired.size());

        for (TranslationHistory history : expired) {
            // Xóa file output
            deleteFileIfExists(history.getOutputPath());
            // Xóa file upload gốc
            deleteFileIfExists(history.getUploadPath());

            // Xóa path trong DB (giữ record lịch sử)
            history.setOutputPath(null);
            history.setUploadPath(null);
            historyRepository.save(history);

            log.info("Cleaned up task {} - files deleted", history.getTaskId());
        }
    }

    private void deleteFileIfExists(String filePath) {
        if (filePath == null) return;
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.debug("Deleted file: {}", filePath);
            }
        } catch (IOException e) {
            log.warn("Failed to delete file {}: {}", filePath, e.getMessage());
        }
    }
}
