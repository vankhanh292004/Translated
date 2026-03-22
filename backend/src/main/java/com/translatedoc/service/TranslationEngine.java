package com.translatedoc.service;

import java.util.List;

/**
 * Interface chung cho các dịch vụ dịch thuật.
 * Có thể switch giữa Google Translate và OpenAI.
 */
public interface TranslationEngine {

    /**
     * Dịch một đoạn văn bản.
     */
    String translate(String text, String sourceLang, String targetLang);

    /**
     * Dịch nhiều đoạn văn bản (batch).
     * Mặc định gọi translate() từng cái, nhưng có thể override để tối ưu.
     */
    default List<String> translateBatch(List<String> texts, String sourceLang, String targetLang) {
        return texts.stream()
                .map(text -> {
                    if (text == null || text.isBlank() || "---PAGE_BREAK---".equals(text)) {
                        return text;
                    }
                    return translate(text, sourceLang, targetLang);
                })
                .toList();
    }
}
