package com.ramanuj.docmind.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SharedChatViewDto(
		String shareToken,
		String title,
		UUID activeDocumentId,
		String compactedSummary,
		Instant createdAt,
		List<ChatMessageDto> messages) {
}