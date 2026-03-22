package com.translatedoc.dto;

public record TranslateRequest(
        String sourceLang,
        String targetLang
) {}
