package com.ramanuj.docmind.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
/**
 * Request payload for running a LangChain4j structured document audit.
 */
public class DocumentAuditRequestDto {

	@NotNull(message = "Document ID is required")
	private UUID documentId;

	@NotBlank(message = "Audit focus is required")
	private String focus;


	public DocumentAuditRequestDto() {}

	public DocumentAuditRequestDto(UUID documentId, String focus) {
		this.documentId = documentId;
		this.focus = focus;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public String getFocus() {
		return focus;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setFocus(String focus) {
		this.focus = focus;
	}
}