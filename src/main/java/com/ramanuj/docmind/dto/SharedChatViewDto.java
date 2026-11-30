package com.ramanuj.docmind.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SharedChatViewDto(
		String shareToken,
		String title,
		UUID activeDocumentId,
		String compactedSummary,
		LocalDateTime createdAt,
		List<ChatMessageDto> messages) {
}