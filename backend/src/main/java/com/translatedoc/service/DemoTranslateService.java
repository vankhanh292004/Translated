package com.translatedoc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Translation Engine sử dụng Google Translate free endpoint (không cần API key).
 * Kích hoạt bằng: translate.engine=demo trong application.properties
 */
@Service
@ConditionalOnProperty(name = "translate.engine", havingValue = "demo")
public class DemoTranslateService implements TranslationEngine {

    private static final Logger log = LoggerFactory.getLogger(DemoTranslateService.class);
    private static final String GOOGLE_TRANSLATE_URL = "https://translate.googleapis.com/translate_a/single";
    private static final int MAX_CHARS_PER_REQUEST = 4500;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public DemoTranslateService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        this.objectMapper = new ObjectMapper();
        log.info(">>> Google Translate (free) Engine active <<<");
    }

    @Override
    public String translate(String text, String sourceLang, String targetLang) {
        if (text == null || text.isBlank()) return text;
        try {
            return callGoogleTranslate(text, sourceLang, targetLang);
        } catch (Exception e) {
            log.warn("Translation error: {}", e.getMessage());
            return text;
        }
    }

    private String callGoogleTranslate(String text, String sourceLang, String targetLang) throws Exception {
        String sl = "auto".equals(sourceLang) ? "auto" : sourceLang;
        String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);

        String url = GOOGLE_TRANSLATE_URL
                + "?client=gtx"
                + "&sl=" + sl
                + "&tl=" + targetLang
                + "&dt=t"
                + "&q=" + encodedText;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Mozilla/5.0")
                .GET()
                .build();

        int maxRetries = 3;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 429) {
                if (attempt < maxRetries) {
                    long waitMs = 2000L * (attempt + 1);
                    log.debug("Rate limited, waiting {}ms (retry {}/{})", waitMs, attempt + 1, maxRetries);
                    Thread.sleep(waitMs);
                    continue;
                }
                throw new RuntimeException("Google Translate rate limited after " + maxRetries + " retries");
            }

            if (response.statusCode() != 200) {
                throw new RuntimeException("Google Translate returned status: " + response.statusCode());
            }

            // Parse response: [[["translated text","original text",null,null,10]],null,"vi"]
            JsonNode root = objectMapper.readTree(response.body());
            StringBuilder result = new StringBuilder();
            JsonNode sentences = root.get(0);
            if (sentences != null && sentences.isArray()) {
                for (JsonNode sentence : sentences) {
                    if (sentence.isArray() && !sentence.isEmpty()) {
                        String part = sentence.get(0).asText();
                        if (part != null) result.append(part);
                    }
                }
            }

            String translated = result.toString();
            if (translated.isEmpty()) {
                throw new RuntimeException("Empty translation result");
            }

            log.debug("Translated: {}... -> {}...",
                    text.substring(0, Math.min(40, text.length())),
                    translated.substring(0, Math.min(40, translated.length())));
            return translated;
        }
        throw new RuntimeException("Google Translate failed after retries");
    }

    @Override
    public List<String> translateBatch(List<String> texts, String sourceLang, String targetLang) {
        List<String> results = new ArrayList<>(texts);

        // Gộp nhiều đoạn thành 1 request, phân cách bằng \n
        List<List<Integer>> groups = new ArrayList<>();
        List<Integer> currentGroup = new ArrayList<>();
        int currentLen = 0;

        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i);
            if (text == null || text.isBlank() || "---PAGE_BREAK---".equals(text)) {
                if (!currentGroup.isEmpty()) {
                    groups.add(currentGroup);
                    currentGroup = new ArrayList<>();
                    currentLen = 0;
                }
                continue;
            }
            if (currentLen + text.length() + 1 > MAX_CHARS_PER_REQUEST && !currentGroup.isEmpty()) {
                groups.add(currentGroup);
                currentGroup = new ArrayList<>();
                currentLen = 0;
            }
            currentGroup.add(i);
            currentLen += text.length() + 1;
        }
        if (!currentGroup.isEmpty()) groups.add(currentGroup);

        log.info("Translating {} paragraphs in {} API calls", texts.size(), groups.size());

        int apiCalls = 0;
        for (List<Integer> group : groups) {
            // Nối text trong group bằng newline
            StringBuilder combined = new StringBuilder();
            for (int idx : group) {
                if (!combined.isEmpty()) combined.append("\n");
                combined.append(texts.get(idx));
            }

            try {
                String translated = callGoogleTranslate(combined.toString(), sourceLang, targetLang);
                apiCalls++;

                // Tách kết quả theo newline
                String[] parts = translated.split("\n", -1);
                for (int j = 0; j < group.size(); j++) {
                    int idx = group.get(j);
                    if (j < parts.length) {
                        results.set(idx, parts[j].trim());
                    }
                }

                // Delay nhẹ giữa các call
                if (apiCalls < groups.size()) {
                    Thread.sleep(300);
                }
            } catch (Exception e) {
                log.warn("Failed to translate group {}/{}: {}", apiCalls + 1, groups.size(), e.getMessage());
            }

            if (apiCalls % 5 == 0) {
                log.info("Progress: {}/{} API calls", apiCalls, groups.size());
            }
        }

        log.info("Batch translation completed: {} API calls for {} paragraphs", apiCalls, texts.size());
        return results;
    }
}
