package com.ramanuj.docmind.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Current state snapshot of a LangGraph4j HITL workflow thread.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HitlWorkflowStatusDto {

	private String threadId;
	private UUID documentId;
	private String actionType;
	private String proposedSummary;
	private String riskLevel;
	private String status;
	private String nextNode;
	private String reviewerComment;
	private LocalDateTime updatedAt;
}