package com.ramanuj.docmind.dto;

import java.time.Instant;

public record ShareConversationResponseDto(
		String shareToken,
		String sharePath,
		Instant createdAt,
		Instant expiresAt,
		boolean active) {
}