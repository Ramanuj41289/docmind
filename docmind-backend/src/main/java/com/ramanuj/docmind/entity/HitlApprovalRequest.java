package com.ramanuj.docmind.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
/**
 * Persists LangGraph4j Human-in-the-Loop (HITL) workflow checkpoints and
 * decisions.
 */
@Entity
@Table(name = "hitl_approval_requests")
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
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;


	public HitlApprovalRequest() {}

	public HitlApprovalRequest(Long id, String threadId, Long userId, UUID documentId, String actionType, String proposedSummary, String riskLevel, String status, String reviewerComment, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.threadId = threadId;
		this.userId = userId;
		this.documentId = documentId;
		this.actionType = actionType;
		this.proposedSummary = proposedSummary;
		this.riskLevel = riskLevel;
		this.status = status;
		this.reviewerComment = reviewerComment;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public String getThreadId() {
		return threadId;
	}

	public Long getUserId() {
		return userId;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public String getActionType() {
		return actionType;
	}

	public String getProposedSummary() {
		return proposedSummary;
	}

	public String getRiskLevel() {
		return riskLevel;
	}

	public String getStatus() {
		return status;
	}

	public String getReviewerComment() {
		return reviewerComment;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setThreadId(String threadId) {
		this.threadId = threadId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setActionType(String actionType) {
		this.actionType = actionType;
	}

	public void setProposedSummary(String proposedSummary) {
		this.proposedSummary = proposedSummary;
	}

	public void setRiskLevel(String riskLevel) {
		this.riskLevel = riskLevel;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public void setReviewerComment(String reviewerComment) {
		this.reviewerComment = reviewerComment;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static HitlApprovalRequestBuilder builder() {
		return new HitlApprovalRequestBuilder();
	}

	public static class HitlApprovalRequestBuilder {
		private Long id;
		private String threadId;
		private Long userId;
		private UUID documentId;
		private String actionType;
		private String proposedSummary;
		private String riskLevel;
		private String status;
		private String reviewerComment;
		private Instant createdAt;
		private Instant updatedAt;
		public HitlApprovalRequestBuilder id(Long id) {
			this.id = id;
			return this;
		}
		public HitlApprovalRequestBuilder threadId(String threadId) {
			this.threadId = threadId;
			return this;
		}
		public HitlApprovalRequestBuilder userId(Long userId) {
			this.userId = userId;
			return this;
		}
		public HitlApprovalRequestBuilder documentId(UUID documentId) {
			this.documentId = documentId;
			return this;
		}
		public HitlApprovalRequestBuilder actionType(String actionType) {
			this.actionType = actionType;
			return this;
		}
		public HitlApprovalRequestBuilder proposedSummary(String proposedSummary) {
			this.proposedSummary = proposedSummary;
			return this;
		}
		public HitlApprovalRequestBuilder riskLevel(String riskLevel) {
			this.riskLevel = riskLevel;
			return this;
		}
		public HitlApprovalRequestBuilder status(String status) {
			this.status = status;
			return this;
		}
		public HitlApprovalRequestBuilder reviewerComment(String reviewerComment) {
			this.reviewerComment = reviewerComment;
			return this;
		}
		public HitlApprovalRequestBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public HitlApprovalRequestBuilder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}
		public HitlApprovalRequest build() {
			return new HitlApprovalRequest(this.id, this.threadId, this.userId, this.documentId, this.actionType, this.proposedSummary, this.riskLevel, this.status, this.reviewerComment, this.createdAt, this.updatedAt);
		}
	}
}