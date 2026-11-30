package com.ramanuj.docmind.dto;

public record CompactConversationResponseDto(
		String conversationId,
		String summary,
		Long compactedUpToMessageId,
		int summarizedMessageCount) {
}