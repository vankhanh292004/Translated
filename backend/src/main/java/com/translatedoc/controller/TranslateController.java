package com.translatedoc.controller;

import com.translatedoc.dto.ExtractedContent;
import com.translatedoc.dto.TranslateResponse;
import com.translatedoc.entity.TranslationHistory;
import com.translatedoc.entity.User;
import com.translatedoc.repository.UserRepository;
import com.translatedoc.security.JwtTokenProvider;
import com.translatedoc.service.FileTranslationService;
import com.translatedoc.service.SystemConfigService;
import com.translatedoc.service.TranslationHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class TranslateController {

    private static final Logger log = LoggerFactory.getLogger(TranslateController.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt");
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024; // 20MB

    private final FileTranslationService fileTranslationService;
    private final TranslationHistoryService historyService;
    private final SystemConfigService configService;
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public TranslateController(
            FileTranslationService fileTranslationService,
            TranslationHistoryService historyService,
            SystemConfigService configService,
            UserRepository userRepository,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.fileTranslationService = fileTranslationService;
        this.historyService = historyService;
        this.configService = configService;
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * POST /api/translate
     * Upload file + chọn ngôn ngữ → nhận file đã dịch.
     * Hỗ trợ cả khách (anonymous) và người dùng đã đăng nhập.
     */
    @PostMapping("/translate")
    public ResponseEntity<?> translateFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sourceLang") String sourceLang,
            @RequestParam("targetLang") String targetLang,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            // Validate input
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(
                        new TranslateResponse(null, "error", null, null, null, "File is empty"));
            }
            if (file.getSize() > MAX_FILE_SIZE) {
                return ResponseEntity.badRequest().body(
                        new TranslateResponse(null, "error", null, null, null, "File exceeds 20MB limit"));
            }

            String originalName = file.getOriginalFilename();
            if (originalName == null || !originalName.contains(".")) {
                return ResponseEntity.badRequest().body(
                        new TranslateResponse(null, "error", null, null, null, "Invalid file name"));
            }

            String extension = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                return ResponseEntity.badRequest().body(
                        new TranslateResponse(null, "error", null, null, null,
                                "Unsupported file type: " + extension + ". Allowed: PDF, DOCX, TXT"));
            }

            if (sourceLang.equals(targetLang)) {
                return ResponseEntity.badRequest().body(
                        new TranslateResponse(null, "error", null, null, null,
                                "Source and target language must be different"));
            }

            // Resolve user from JWT (optional)
            User user = resolveUser(authHeader);

            // Rate limiting
            if (user != null) {
                int maxPerDay = configService.getInt("max_files_per_day_user", 10);
                long todayCount = historyService.countTodayTranslations(user.getId());
                if (todayCount >= maxPerDay) {
                    return ResponseEntity.status(429).body(
                            new TranslateResponse(null, "error", null, null, null,
                                    "Bạn đã đạt giới hạn " + maxPerDay + " file/ngày. Vui lòng thử lại vào ngày mai."));
                }
            }

            // Translate
            int expiryHours = configService.getInt("file_expiry_hours", 48);
            FileTranslationService.TranslationResult result = fileTranslationService.translateFile(file, sourceLang, targetLang);

            // Build paragraph pairs for side-by-side preview
            List<TranslateResponse.ParagraphPair> paragraphPairs = null;
            if (result.originalTexts() != null && result.translatedTexts() != null) {
                paragraphPairs = new java.util.ArrayList<>();
                for (int i = 0; i < result.originalTexts().size(); i++) {
                    String orig = result.originalTexts().get(i);
                    String trans = i < result.translatedTexts().size() ? result.translatedTexts().get(i) : "";
                    if (orig != null && !orig.isBlank() && !"---PAGE_BREAK---".equals(orig)) {
                        paragraphPairs.add(new TranslateResponse.ParagraphPair(orig, trans));
                    }
                }
            }

            // Save history
            TranslationHistory history = historyService.createRecord(
                    user, result.taskId(), originalName, extension,
                    file.getSize(), sourceLang, targetLang, result.uploadPath()
            );
            historyService.markCompleted(history, result.outputFileName(),
                    result.outputPath(), LocalDateTime.now().plusHours(expiryHours));

            return ResponseEntity.ok(new TranslateResponse(
                    result.taskId(),
                    "completed",
                    "/api/download/" + result.outputFileName(),
                    originalName,
                    result.outputFileName(),
                    "Translation completed successfully",
                    paragraphPairs
            ));

        } catch (Exception e) {
            log.error("Translation error", e);
            return ResponseEntity.internalServerError().body(
                    new TranslateResponse(null, "error", null, null, null,
                            "Translation failed: " + e.getMessage()));
        }
    }

    /**
     * GET /api/download/{fileName}
     */
    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        try {
            if (!fileName.matches("^[a-zA-Z0-9_\\-\\.]+$")) {
                return ResponseEntity.badRequest().build();
            }

            Path filePath = fileTranslationService.getOutputFile(fileName);
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            byte[] fileBytes = Files.readAllBytes(filePath);
            ByteArrayResource resource = new ByteArrayResource(fileBytes);
            String contentType = determineContentType(fileName);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + sanitizeFileName(fileName) + "\"")
                    .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION)
                    .contentLength(fileBytes.length)
                    .body(resource);

        } catch (SecurityException e) {
            log.warn("Security violation: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (IOException e) {
            log.error("Download error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * POST /api/preview
     * Upload file → trích xuất nội dung → trả về text để hiển thị preview.
     */
    @PostMapping("/preview")
    public ResponseEntity<?> previewFile(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
            }

            String originalName = file.getOriginalFilename();
            if (originalName == null || !originalName.contains(".")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid file name"));
            }

            String extension = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Unsupported file type"));
            }

            ExtractedContent content = fileTranslationService.extractContent(file, extension);

            List<Map<String, Object>> paragraphs = content.paragraphs().stream()
                    .filter(p -> p.text() != null && !p.text().isBlank() && !"---PAGE_BREAK---".equals(p.text()))
                    .map(p -> {
                        Map<String, Object> map = new java.util.LinkedHashMap<>();
                        map.put("text", p.text());
                        map.put("bold", p.bold());
                        map.put("italic", p.italic());
                        map.put("fontSize", p.fontSize());
                        return map;
                    })
                    .toList();

            return ResponseEntity.ok(Map.of(
                    "fileName", originalName,
                    "fileType", extension,
                    "totalParagraphs", paragraphs.size(),
                    "paragraphs", paragraphs
            ));

        } catch (Exception e) {
            log.error("Preview error", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to extract content: " + e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    private User resolveUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        String token = authHeader.substring(7);
        if (!jwtTokenProvider.validateToken(token)) return null;
        String username = jwtTokenProvider.getUsernameFromToken(token);
        return userRepository.findByUsername(username).orElse(null);
    }

    private String determineContentType(String fileName) {
        if (fileName.endsWith(".pdf")) return "application/pdf";
        if (fileName.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (fileName.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName.length() > 9 && fileName.charAt(8) == '_') {
            return fileName.substring(9);
        }
        return fileName;
    }
}
