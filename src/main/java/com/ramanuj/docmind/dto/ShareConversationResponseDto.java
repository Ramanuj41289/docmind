package com.ramanuj.docmind.dto;

import java.time.LocalDateTime;

public record ShareConversationResponseDto(
		String shareToken,
		String sharePath,
		LocalDateTime createdAt,
		LocalDateTime expiresAt,
		boolean active) {
}