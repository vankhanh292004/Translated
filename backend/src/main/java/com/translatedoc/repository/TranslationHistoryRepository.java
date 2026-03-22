package com.translatedoc.repository;

import com.translatedoc.entity.TranslationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TranslationHistoryRepository extends JpaRepository<TranslationHistory, Long> {

    Page<TranslationHistory> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<TranslationHistory> findByTaskId(String taskId);

    /** Count translations for a user within a time range (for rate limiting) */
    @Query("SELECT COUNT(t) FROM TranslationHistory t WHERE t.user.id = :userId AND t.createdAt >= :since")
    long countByUserIdSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    /** Find expired files for auto-cleanup */
    List<TranslationHistory> findByExpiresAtBeforeAndOutputPathIsNotNull(LocalDateTime now);

    /** Find records for a guest (no user) by taskId */
    Optional<TranslationHistory> findByTaskIdAndUserIsNull(String taskId);
}
