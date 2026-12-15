package com.ramanuj.docmind.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ramanuj.docmind.config.SecurityUtils;
import com.ramanuj.docmind.dto.ApiResponse;
import com.ramanuj.docmind.dto.DocumentAuditRequestDto;
import com.ramanuj.docmind.dto.HitlDecisionRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowStatusDto;
import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.service.DocumentAuditService;
import com.ramanuj.docmind.service.HitlWorkflowService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
/**
 * Exposes agentic document audit and stateful LangGraph4j HITL workflow endpoints.
 */
@RestController
@RequestMapping("/api/v1/agent")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Agent", description = "LangChain4j & LangGraph4j agentic workflows")
public class AgentController {
	private final DocumentAuditService documentAuditService;
	private final HitlWorkflowService hitlWorkflowService;

	@Operation(summary = "Audit a document with LangChain4j", description = "Runs a structured risk and findings audit on a document.")
	@PostMapping("/audit")
	public ResponseEntity<ApiResponse<StructuredAuditDto>> auditDocument(
			@Valid @RequestBody DocumentAuditRequestDto request, Authentication authentication) {
		return ok(documentAuditService.auditDocument(
				request.getDocumentId(), request.getFocus(), SecurityUtils.requireUser(authentication)));
	}

	@Operation(summary = "Start HITL workflow", description = "Runs LangGraph4j analysis and pauses at human_review for approval.")
	@PostMapping("/workflows/start")
	public ResponseEntity<ApiResponse<HitlWorkflowStatusDto>> startWorkflow(
			@Valid @RequestBody HitlWorkflowRequestDto request, Authentication authentication) {
		return ok(hitlWorkflowService.startWorkflow(request, SecurityUtils.requireUser(authentication)));
	}

	@Operation(summary = "List pending HITL workflows", description = "Returns all workflows paused at the human_review checkpoint.")
	@GetMapping("/workflows/pending")
	public ResponseEntity<ApiResponse<List<HitlWorkflowStatusDto>>> getPendingWorkflows(
			Authentication authentication) {
		return ok(hitlWorkflowService.getPendingWorkflows(SecurityUtils.requireUser(authentication)));
	}

	@Operation(summary = "Approve or reject HITL workflow", description = "Resumes a paused LangGraph4j workflow with a human decision.")
	@PostMapping("/workflows/{threadId}/decision")
	public ResponseEntity<ApiResponse<HitlWorkflowStatusDto>> decideWorkflow(
			@PathVariable String threadId,
			@Valid @RequestBody HitlDecisionRequestDto decision,
			Authentication authentication) {
		return ok(hitlWorkflowService.decideWorkflow(
				threadId, decision, SecurityUtils.requireUser(authentication)));
	}

	private <T> ResponseEntity<ApiResponse<T>> ok(T data) {
		return ResponseEntity.ok(ApiResponse.<T>builder().success(true).data(data)
				.timestamp(Instant.now()).build());
	}


	public AgentController(DocumentAuditService documentAuditService, HitlWorkflowService hitlWorkflowService) {
		this.documentAuditService = documentAuditService;
		this.hitlWorkflowService = hitlWorkflowService;
	}
}