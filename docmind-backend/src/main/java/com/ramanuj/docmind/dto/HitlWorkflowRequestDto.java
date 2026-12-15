package com.ramanuj.docmind.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
/**
 * Request to launch a LangGraph4j HITL workflow on a document.
 */
public class HitlWorkflowRequestDto {

	@NotNull(message = "Document ID is required")
	private UUID documentId;

	@NotBlank(message = "Action type is required")
	private String actionType;

	@NotBlank(message = "Focus or instruction is required")
	private String focus;


	public HitlWorkflowRequestDto() {}

	public HitlWorkflowRequestDto(UUID documentId, String actionType, String focus) {
		this.documentId = documentId;
		this.actionType = actionType;
		this.focus = focus;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public String getActionType() {
		return actionType;
	}

	public String getFocus() {
		return focus;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setActionType(String actionType) {
		this.actionType = actionType;
	}

	public void setFocus(String focus) {
		this.focus = focus;
	}
}