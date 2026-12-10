package com.ramanuj.docmind.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to launch a LangGraph4j HITL workflow on a document.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HitlWorkflowRequestDto {

	@NotNull(message = "Document ID is required")
	private UUID documentId;

	@NotBlank(message = "Action type is required")
	private String actionType;

	@NotBlank(message = "Focus or instruction is required")
	private String focus;
}