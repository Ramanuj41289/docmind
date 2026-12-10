package com.ramanuj.docmind.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Human reviewer decision to approve or reject a paused LangGraph4j workflow.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HitlDecisionRequestDto {
	private boolean approved;
	private String comment;
}