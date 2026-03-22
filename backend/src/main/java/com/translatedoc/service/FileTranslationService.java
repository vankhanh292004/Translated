package com.translatedoc.service;

import com.translatedoc.dto.ExtractedContent;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.List;
import java.util.UUID;

/**
 * Service chính điều phối toàn bộ quy trình dịch file:
 * 1. Lưu file upload vào thư mục tạm (temp/uploads)
 * 2. Trích xuất text (Extract)
 * 3. Gọi Translation Engine để dịch
 * 4. Tạo file mới với nội dung đã dịch (Rebuild) → lưu vào thư mục output
 * 5. Trả về TranslationResult
 */
@Service
public class FileTranslationService {

    private static final Logger log = LoggerFactory.getLogger(FileTranslationService.class);

    private final DocxService docxService;
    private final PdfService pdfService;
    private final TxtService txtService;
    private final TranslationEngine translationEngine;

    @Value("${translate.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${translate.output-dir:./outputs}")
    private String outputDir;

    /** Record trả về kết quả dịch */
    public record TranslationResult(
            String taskId,
            String outputFileName,
            String outputPath,
            String uploadPath,
            List<String> originalTexts,
            List<String> translatedTexts
    ) {}

    public FileTranslationService(
            DocxService docxService,
            PdfService pdfService,
            TxtService txtService,
            TranslationEngine translationEngine
    ) {
        this.docxService = docxService;
        this.pdfService = pdfService;
        this.txtService = txtService;
        this.translationEngine = translationEngine;
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(Paths.get(uploadDir));
        Files.createDirectories(Paths.get(outputDir));
        log.info("Upload dir: {}, Output dir: {}", uploadDir, outputDir);
    }

    /**
     * Quy trình dịch file chính.
     */
    public TranslationResult translateFile(MultipartFile file, String sourceLang, String targetLang) throws IOException {
        String originalName = file.getOriginalFilename();
        if (originalName == null) {
            throw new IllegalArgumentException("File name is required");
        }

        String extension = getExtension(originalName).toLowerCase();
        String taskId = UUID.randomUUID().toString().substring(0, 8);

        log.info("[{}] Bắt đầu dịch: {} ({} -> {})", taskId, originalName, sourceLang, targetLang);

        // Bước 0: Lưu file upload vào thư mục tạm
        Path uploadPath = Paths.get(uploadDir, taskId + "_" + originalName);
        file.transferTo(uploadPath.toFile());
        log.info("[{}] Lưu file upload: {}", taskId, uploadPath);

        // Bước 1: Trích xuất văn bản từ file đã lưu
        ExtractedContent content;
        PdfService.PdfExtraction pdfExtraction = null;
        byte[] pdfBytes = null;

        if ("pdf".equals(extension)) {
            pdfBytes = Files.readAllBytes(uploadPath);
            pdfExtraction = pdfService.extractTextWithPositions(new java.io.ByteArrayInputStream(pdfBytes));
            content = pdfExtraction.content();
        } else {
            try (InputStream is = Files.newInputStream(uploadPath)) {
                content = switch (extension) {
                    case "docx" -> docxService.extractText(is);
                    case "txt" -> txtService.extractText(is);
                    default -> throw new IllegalArgumentException("Unsupported file type: " + extension);
                };
            }
        }

        log.info("[{}] Trích xuất được {} đoạn văn", taskId, content.paragraphs().size());

        // Bước 2: Dịch văn bản
        List<String> originalTexts = content.paragraphs().stream()
                .map(ExtractedContent.Paragraph::text)
                .toList();

        List<String> translatedTexts = translationEngine.translateBatch(originalTexts, sourceLang, targetLang);

        log.info("[{}] Dịch xong {} đoạn", taskId, translatedTexts.size());

        // Bước 3: Tạo file output
        String baseName = originalName.substring(0, originalName.lastIndexOf('.'));
        String safeBaseName = toAsciiSafe(baseName);
        String outputFileName = taskId + "_" + safeBaseName + "_" + targetLang + "." + extension;
        Path outputPath = Paths.get(outputDir, outputFileName);

        try (OutputStream os = new FileOutputStream(outputPath.toFile())) {
            if ("pdf".equals(extension) && pdfExtraction != null) {
                pdfService.rebuildFileWithLayout(pdfBytes, pdfExtraction.lines(), translatedTexts, os);
            } else {
                switch (extension) {
                    case "docx" -> docxService.rebuildFile(content, translatedTexts, os);
                    case "txt" -> txtService.rebuildFile(translatedTexts, os);
                }
            }
        }

        log.info("[{}] Tạo file output: {}", taskId, outputPath);

        return new TranslationResult(
                taskId,
                outputFileName,
                outputPath.toString(),
                uploadPath.toString(),
                originalTexts,
                translatedTexts
        );
    }

    /**
     * Trích xuất nội dung file để preview (không dịch).
     */
    public ExtractedContent extractContent(MultipartFile file, String extension) throws IOException {
        try (InputStream is = file.getInputStream()) {
            return switch (extension.toLowerCase()) {
                case "docx" -> docxService.extractText(is);
                case "pdf" -> pdfService.extractText(is);
                case "txt" -> txtService.extractText(is);
                default -> throw new IllegalArgumentException("Unsupported file type: " + extension);
            };
        }
    }

    /**
     * Chuyển tên file thành ASCII-safe: loại bỏ dấu, thay khoảng trắng/ký tự đặc biệt bằng underscore.
     */
    private String toAsciiSafe(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD);
        String noDiacritics = normalized.replaceAll("[\\p{InCombiningDiacriticalMarks}]", "");
        String replaced = noDiacritics.replaceAll("[đĐ]", "d");
        return replaced.replaceAll("[^a-zA-Z0-9._-]", "_").replaceAll("_+", "_");
    }

    private String getExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0) {
            throw new IllegalArgumentException("File has no extension");
        }
        return filename.substring(dotIndex + 1);
    }

    /**
     * Lấy file đã dịch theo tên.
     */
    public Path getOutputFile(String fileName) {
        Path path = Paths.get(outputDir, fileName).normalize();
        if (!path.startsWith(Paths.get(outputDir).normalize())) {
            throw new SecurityException("Invalid file path");
        }
        return path;
    }
}
