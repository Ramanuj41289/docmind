package com.ramanuj.docmind.service;

import java.util.List;

import com.ramanuj.docmind.dto.HitlDecisionRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowStatusDto;
import com.ramanuj.docmind.entity.User;

/**
 * Manages stateful LangGraph4j workflows with Human-in-the-Loop (HITL) checkpoints.
 */
public interface HitlWorkflowService {
	HitlWorkflowStatusDto startWorkflow(HitlWorkflowRequestDto request, User user);
	List<HitlWorkflowStatusDto> getPendingWorkflows(User user);
	HitlWorkflowStatusDto decideWorkflow(String threadId, HitlDecisionRequestDto decision, User user);
}