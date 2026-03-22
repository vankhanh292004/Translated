package com.translatedoc.dto;

public record AuthResponse(
        String token,
        String username,
        String fullName,
        String role,
        String message
) {}
