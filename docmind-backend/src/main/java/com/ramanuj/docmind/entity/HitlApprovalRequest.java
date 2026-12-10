package com.ramanuj.docmind.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Persists LangGraph4j Human-in-the-Loop (HITL) workflow checkpoints and
 * decisions.
 */
@Entity
@Table(name = "hitl_approval_requests")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HitlApprovalRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String threadId;

	@Column(nullable = false)
	private Long userId;

	@Column(nullable = false)
	private UUID documentId;

	@Column(nullable = false, length = 100)
	private String actionType;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String proposedSummary;

	@Column(nullable = false, length = 20)
	private String riskLevel;

	@Column(nullable = false, length = 30)
	private String status;

	@Column(columnDefinition = "TEXT")
	private String reviewerComment;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	@Column(nullable = false)
	private LocalDateTime updatedAt;
}