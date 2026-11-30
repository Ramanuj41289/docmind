package com.ramanuj.docmind.a2a;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ramanuj.docmind.dto.ChatRequestDto;
import com.ramanuj.docmind.dto.ChatResponseDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.SearchRequestDto;
import com.ramanuj.docmind.dto.SearchResultDto;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.service.ConversationService;
import com.ramanuj.docmind.service.GuardrailService;
import com.ramanuj.docmind.service.RagService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class A2aOrchestratorService {

	private static final String AGENT_NAME = "docmind-orchestrator";

	private final RagService ragService;
	private final ConversationService conversationService;
	private final GuardrailService guardrailService;

	public A2aTaskResponse executeTask(A2aTaskRequest request, User user) {
		String taskId = request.taskId() != null && !request.taskId().isBlank()
				? request.taskId()
				: UUID.randomUUID().toString();
		String skill = request.skill() != null && !request.skill().isBlank()
				? request.skill().trim().toLowerCase(Locale.ROOT)
				: "document-qa";

		String sanitizedInput = guardrailService.validateAndSanitizeInput(request.message());

		return switch (skill) {
			case "semantic-search" -> {
				SearchResultDto search = ragService.searchSimilarChunks(
						SearchRequestDto.builder()
								.query(sanitizedInput)
								.documentId(request.documentId())
								.build(),
						user);
				yield new A2aTaskResponse(
						taskId,
						"COMPLETED",
						skill,
						AGENT_NAME,
						"Found " + search.getTotalMatches() + " matching chunk(s).",
						request.conversationId(),
						search.getMatches(),
						Map.of("totalMatches", search.getTotalMatches()));
			}
			case "conversation-compact" -> {
				String convId = request.conversationId() != null && !request.conversationId().isBlank()
						? request.conversationId()
						: sanitizedInput;
				CompactConversationResponseDto compacted = conversationService.compactConversation(convId, user);
				String safeSummary = guardrailService.sanitizeOutput(compacted.summary());
				yield new A2aTaskResponse(
						taskId,
						"COMPLETED",
						skill,
						AGENT_NAME,
						safeSummary,
						compacted.conversationId(),
						List.of(),
						Map.of("summarizedMessageCount", compacted.summarizedMessageCount()));
			}
			case "document-qa" -> {
				ChatResponseDto chat = ragService.askQuestion(
						ChatRequestDto.builder()
								.question(sanitizedInput)
								.conversationId(request.conversationId())
								.documentId(request.documentId())
								.build(),
						user);
				yield new A2aTaskResponse(
						taskId,
						"COMPLETED",
						skill,
						AGENT_NAME,
						chat.getAnswer(),
						chat.getConversationId(),
						chat.getCitations() != null ? chat.getCitations() : List.of(),
						chat.getEvalMetadata() != null ? chat.getEvalMetadata() : Map.of());
			}
			default -> throw new IllegalArgumentException("Unsupported A2A skill: " + skill);
		};
	}
}
