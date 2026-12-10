package com.ramanuj.docmind.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for running a LangChain4j structured document audit.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentAuditRequestDto {

	@NotNull(message = "Document ID is required")
	private UUID documentId;

	@NotBlank(message = "Audit focus is required")
	private String focus;
}