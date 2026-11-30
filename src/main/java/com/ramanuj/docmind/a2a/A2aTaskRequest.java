package com.ramanuj.docmind.a2a;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record A2aTaskRequest(
		String taskId,
		String skill,
		@NotBlank(message = "Message is required") String message,
		String conversationId,
		UUID documentId) {
}
