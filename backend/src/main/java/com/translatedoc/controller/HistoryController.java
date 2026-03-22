package com.translatedoc.controller;

import com.translatedoc.dto.TranslationHistoryDto;
import com.translatedoc.entity.User;
import com.translatedoc.repository.UserRepository;
import com.translatedoc.service.TranslationHistoryService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final TranslationHistoryService historyService;
    private final UserRepository userRepository;

    public HistoryController(TranslationHistoryService historyService, UserRepository userRepository) {
        this.historyService = historyService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<Page<TranslationHistoryDto>> getHistory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        Page<TranslationHistoryDto> history = historyService.getUserHistory(user.getId(), page, Math.min(size, 50));
        return ResponseEntity.ok(history);
    }
}
