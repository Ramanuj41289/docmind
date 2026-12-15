package com.ramanuj.docmind.a2a;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.ChatRequestDto;
import com.ramanuj.docmind.dto.ChatResponseDto;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.service.RagService;
@Component
public class DocumentQaSkillHandler implements A2aSkillHandler {

	private final RagService ragService;

	@Override
	public String skillId() {
		return "document-qa";
	}

	@Override
	public Map<String, Object> descriptor() {
		return Map.of("id", skillId(), "name", "Document Q&A", "description",
				"Answer questions grounded in user documents with citations.");
	}

	@Override
	public A2aTaskResponse execute(String taskId, A2aTaskRequest request, String sanitizedInput, User user) {
		ChatResponseDto chat = ragService.askQuestion(ChatRequestDto.builder().question(sanitizedInput)
				.conversationId(request.conversationId()).documentId(request.documentId()).build(), user);
		return new A2aTaskResponse(taskId, "COMPLETED", skillId(), AGENT_NAME, chat.getAnswer(),
				chat.getConversationId(), chat.getCitations() != null ? chat.getCitations() : List.of(),
				chat.getEvalMetadata() != null ? chat.getEvalMetadata() : Map.of());
	}


	public DocumentQaSkillHandler(RagService ragService) {
		this.ragService = ragService;
	}
}
