package com.translatedoc.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * OpenAI GPT Translation Service.
 * Kích hoạt khi translate.engine=openai trong application.properties.
 *
 * GPT-4 dịch rất tự nhiên và hiểu ngữ cảnh tốt hơn Google Translate.
 * Nhược điểm: chậm hơn và tốn kém hơn.
 */
@Service
@ConditionalOnProperty(name = "translate.engine", havingValue = "openai")
public class OpenAiTranslateService implements TranslationEngine {

    private static final Logger log = LoggerFactory.getLogger(OpenAiTranslateService.class);
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";

    private final String apiKey;
    private final String model;
    private final RestTemplate restTemplate = new RestTemplate();

    public OpenAiTranslateService(
            @Value("${translate.openai.api-key}") String apiKey,
            @Value("${translate.openai.model}") String model
    ) {
        this.apiKey = apiKey;
        this.model = model;
        log.info("OpenAI Translate Service initialized with model: {}", model);
    }

    @Override
    public String translate(String text, String sourceLang, String targetLang) {
        if (text == null || text.isBlank()) return text;

        try {
            String prompt = String.format(
                    "Translate the following text from %s to %s. " +
                    "Return ONLY the translated text, nothing else. " +
                    "Preserve the original formatting and line breaks.\n\n%s",
                    "auto".equals(sourceLang) ? "the original language" : sourceLang,
                    targetLang,
                    text
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", "You are a professional translator. Translate accurately and naturally."),
                            Map.of("role", "user", "content", prompt)
                    ),
                    "temperature", 0.3,
                    "max_tokens", 4000
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(OPENAI_API_URL, request, Map.class);

            if (response.getBody() != null) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }

            return text;
        } catch (Exception e) {
            log.error("OpenAI Translate error: {}", e.getMessage());
            return text;
        }
    }
}
