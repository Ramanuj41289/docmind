package com.ramanuj.docmind.a2a;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.service.ConversationCompactionService;
import com.ramanuj.docmind.service.GuardrailService;
@Component
public class ConversationCompactSkillHandler implements A2aSkillHandler {

	private final ConversationCompactionService conversationCompactionService;
	private final GuardrailService guardrailService;

	@Override
	public String skillId() {
		return "conversation-compact";
	}

	@Override
	public Map<String, Object> descriptor() {
		return Map.of("id", skillId(), "name", "Compact Conversation", "description",
				"Summarize older turns while keeping recent turns.");
	}

	@Override
	public A2aTaskResponse execute(String taskId, A2aTaskRequest request, String sanitizedInput, User user) {
		String convId = request.conversationId() != null && !request.conversationId().isBlank()
				? request.conversationId()
				: sanitizedInput;
		CompactConversationResponseDto compacted = conversationCompactionService.compactConversation(convId, user);
		String safeSummary = guardrailService.sanitizeOutput(compacted.summary());
		return new A2aTaskResponse(taskId, "COMPLETED", skillId(), AGENT_NAME, safeSummary,
				compacted.conversationId(), List.of(),
				Map.of("summarizedMessageCount", compacted.summarizedMessageCount()));
	}


	public ConversationCompactSkillHandler(ConversationCompactionService conversationCompactionService, GuardrailService guardrailService) {
		this.conversationCompactionService = conversationCompactionService;
		this.guardrailService = guardrailService;
	}
}
