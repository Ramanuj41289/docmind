package com.ramanuj.docmind.a2a;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ramanuj.docmind.dto.ApiResponse;
import com.ramanuj.docmind.entity.User;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class A2aController {

	private final A2aOrchestratorService orchestratorService;

	@GetMapping("/.well-known/agent.json")
	public ResponseEntity<Map<String, Object>> getAgentCard() {
		Map<String, Object> card = Map.of("name", "DocMind Document Intelligence Agent", "description",
				"Grounded RAG, semantic document search, and conversation compacting agent.", "version", "1.0.0",
				"endpoints", Map.of("a2aTasks", "/api/v1/a2a/tasks", "mcp", "/mcp"), "capabilities",
				Map.of("streaming", true, "guardrails", true, "mcpServer", true), "authentication",
				Map.of("type", "http", "scheme", "bearer"), "skills",
				List.of(Map.of("id", "document-qa", "name", "Document Q&A", "description",
						"Answer questions grounded in user documents with citations."),
						Map.of("id", "semantic-search", "name", "Semantic Search", "description",
								"Search relevant document chunks."),
						Map.of("id", "conversation-compact", "name", "Compact Conversation", "description",
								"Summarize older turns while keeping recent turns.")));
		return ResponseEntity.ok(card);
	}

	@PostMapping("/api/v1/a2a/tasks")
	public ResponseEntity<ApiResponse<A2aTaskResponse>> executeTask(@Valid @RequestBody A2aTaskRequest request,
			Authentication authentication) {
		User user = requireUser(authentication);
		A2aTaskResponse response = orchestratorService.executeTask(request, user);
		return ResponseEntity.ok(ApiResponse.<A2aTaskResponse>builder().success(true).message("A2A task completed")
				.data(response).timestamp(LocalDateTime.now()).build());
	}

	private User requireUser(Authentication authentication) {
		if (authentication != null && authentication.getPrincipal() instanceof User user) {
			return user;
		}
		throw new AccessDeniedException("Authenticated user is required");
	}
}
