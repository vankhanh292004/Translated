package com.translatedoc.service;

import com.google.cloud.translate.Translate;
import com.google.cloud.translate.TranslateOptions;
import com.google.cloud.translate.Translation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Google Cloud Translation API.
 * Kích hoạt khi translate.engine=google trong application.properties.
 *
 * Để sử dụng:
 * 1. Tạo project trên Google Cloud Console
 * 2. Bật Cloud Translation API
 * 3. Tạo API Key và đặt vào application.properties
 */
@Service
@ConditionalOnProperty(name = "translate.engine", havingValue = "google", matchIfMissing = true)
public class GoogleTranslateService implements TranslationEngine {

    private static final Logger log = LoggerFactory.getLogger(GoogleTranslateService.class);

    /** Giới hạn ký tự mỗi lần gọi API (Google cho phép tối đa ~5000 ký tự/request) */
    private static final int MAX_CHARS_PER_REQUEST = 4500;

    private final Translate translateClient;

    public GoogleTranslateService(@Value("${translate.google.api-key}") String apiKey) {
        this.translateClient = TranslateOptions.newBuilder()
                .setApiKey(apiKey)
                .build()
                .getService();
        log.info("Google Translate Service initialized");
    }

    @Override
    public String translate(String text, String sourceLang, String targetLang) {
        if (text == null || text.isBlank()) return text;

        try {
            Translate.TranslateOption srcOption = "auto".equals(sourceLang)
                    ? Translate.TranslateOption.sourceLanguage(null)
                    : Translate.TranslateOption.sourceLanguage(sourceLang);

            Translation translation = translateClient.translate(
                    text,
                    srcOption,
                    Translate.TranslateOption.targetLanguage(targetLang),
                    Translate.TranslateOption.format("text")
            );
            return translation.getTranslatedText();
        } catch (Exception e) {
            log.error("Google Translate error: {}", e.getMessage());
            return text; // Trả về text gốc nếu lỗi
        }
    }

    @Override
    public List<String> translateBatch(List<String> texts, String sourceLang, String targetLang) {
        List<String> results = new ArrayList<>();

        // Chia nhỏ batch để không vượt giới hạn API
        List<String> currentBatch = new ArrayList<>();
        int currentChars = 0;

        for (String text : texts) {
            if (text == null || text.isBlank() || "---PAGE_BREAK---".equals(text)) {
                // Flush current batch trước
                if (!currentBatch.isEmpty()) {
                    results.addAll(translateBatchInternal(currentBatch, sourceLang, targetLang));
                    currentBatch.clear();
                    currentChars = 0;
                }
                results.add(text);
                continue;
            }

            if (currentChars + text.length() > MAX_CHARS_PER_REQUEST && !currentBatch.isEmpty()) {
                results.addAll(translateBatchInternal(currentBatch, sourceLang, targetLang));
                currentBatch.clear();
                currentChars = 0;
            }

            currentBatch.add(text);
            currentChars += text.length();
        }

        if (!currentBatch.isEmpty()) {
            results.addAll(translateBatchInternal(currentBatch, sourceLang, targetLang));
        }

        return results;
    }

    private List<String> translateBatchInternal(List<String> texts, String sourceLang, String targetLang) {
        try {
            Translate.TranslateOption srcOption = "auto".equals(sourceLang)
                    ? Translate.TranslateOption.sourceLanguage(null)
                    : Translate.TranslateOption.sourceLanguage(sourceLang);

            List<Translation> translations = translateClient.translate(
                    texts,
                    srcOption,
                    Translate.TranslateOption.targetLanguage(targetLang),
                    Translate.TranslateOption.format("text")
            );

            return translations.stream()
                    .map(Translation::getTranslatedText)
                    .toList();
        } catch (Exception e) {
            log.error("Google Translate batch error: {}", e.getMessage());
            return texts; // Trả về text gốc nếu lỗi
        }
    }
}
