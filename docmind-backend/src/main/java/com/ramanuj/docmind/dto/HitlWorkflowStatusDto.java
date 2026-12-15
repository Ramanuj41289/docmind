package com.ramanuj.docmind.dto;

import java.time.Instant;
import java.util.UUID;
/**
 * Current state snapshot of a LangGraph4j HITL workflow thread.
 */
public class HitlWorkflowStatusDto {

	private String threadId;
	private UUID documentId;
	private String actionType;
	private String proposedSummary;
	private String riskLevel;
	private String status;
	private String nextNode;
	private String reviewerComment;
	private Instant updatedAt;


	public HitlWorkflowStatusDto() {}

	public HitlWorkflowStatusDto(String threadId, UUID documentId, String actionType, String proposedSummary, String riskLevel, String status, String nextNode, String reviewerComment, Instant updatedAt) {
		this.threadId = threadId;
		this.documentId = documentId;
		this.actionType = actionType;
		this.proposedSummary = proposedSummary;
		this.riskLevel = riskLevel;
		this.status = status;
		this.nextNode = nextNode;
		this.reviewerComment = reviewerComment;
		this.updatedAt = updatedAt;
	}

	public String getThreadId() {
		return threadId;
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

	public String getNextNode() {
		return nextNode;
	}

	public String getReviewerComment() {
		return reviewerComment;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setThreadId(String threadId) {
		this.threadId = threadId;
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

	public void setNextNode(String nextNode) {
		this.nextNode = nextNode;
	}

	public void setReviewerComment(String reviewerComment) {
		this.reviewerComment = reviewerComment;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static HitlWorkflowStatusDtoBuilder builder() {
		return new HitlWorkflowStatusDtoBuilder();
	}

	public static class HitlWorkflowStatusDtoBuilder {
		private String threadId;
		private UUID documentId;
		private String actionType;
		private String proposedSummary;
		private String riskLevel;
		private String status;
		private String nextNode;
		private String reviewerComment;
		private Instant updatedAt;
		public HitlWorkflowStatusDtoBuilder threadId(String threadId) {
			this.threadId = threadId;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder documentId(UUID documentId) {
			this.documentId = documentId;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder actionType(String actionType) {
			this.actionType = actionType;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder proposedSummary(String proposedSummary) {
			this.proposedSummary = proposedSummary;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder riskLevel(String riskLevel) {
			this.riskLevel = riskLevel;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder status(String status) {
			this.status = status;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder nextNode(String nextNode) {
			this.nextNode = nextNode;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder reviewerComment(String reviewerComment) {
			this.reviewerComment = reviewerComment;
			return this;
		}
		public HitlWorkflowStatusDtoBuilder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}
		public HitlWorkflowStatusDto build() {
			return new HitlWorkflowStatusDto(this.threadId, this.documentId, this.actionType, this.proposedSummary, this.riskLevel, this.status, this.nextNode, this.reviewerComment, this.updatedAt);
		}
	}
}