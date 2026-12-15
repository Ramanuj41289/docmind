package com.ramanuj.docmind.dto;
/**
 * Human reviewer decision to approve or reject a paused LangGraph4j workflow.
 */
public class HitlDecisionRequestDto {
	private boolean approved;
	private String comment;


	public HitlDecisionRequestDto() {}

	public HitlDecisionRequestDto(boolean approved, String comment) {
		this.approved = approved;
		this.comment = comment;
	}

	public boolean isApproved() {
		return approved;
	}

	public String getComment() {
		return comment;
	}

	public void setApproved(boolean approved) {
		this.approved = approved;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}
}