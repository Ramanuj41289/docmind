package com.ramanuj.docmind.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Conversation", description = "Conversation metadata used to identify and display a user's chat history.")
public record ConversationDto(
		@Schema(description = "Unique conversation identifier.", example = "conv-7f42d1") String id,
		@Schema(description = "Conversation title.", example = "Annual Report Analysis") String title,
		@Schema(description = "Date and time when the conversation was created.", example = "2026-11-25T14:30:00") LocalDateTime createdAt,
		@Schema(description = "Date and time when the conversation was last updated.", example = "2026-11-26T01:30:00") LocalDateTime updatedAt,
		@Schema(description = "Active document scope for this conversation, if any.") UUID activeDocumentId,
		@Schema(description = "Compacted summary of older messages, if compacted.") String compactedSummary,
		@Schema(description = "Last message ID included in the compacted summary.") Long compactedUpToMessageId) {

	public ConversationDto(String id, String title, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this(id, title, createdAt, updatedAt, null, null, null);
	}
}