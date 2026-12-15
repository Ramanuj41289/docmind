package com.ramanuj.docmind.a2a;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.SearchRequestDto;
import com.ramanuj.docmind.dto.SearchResultDto;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.service.RagService;
@Component
public class SemanticSearchSkillHandler implements A2aSkillHandler {

	private final RagService ragService;

	@Override
	public String skillId() {
		return "semantic-search";
	}

	@Override
	public Map<String, Object> descriptor() {
		return Map.of("id", skillId(), "name", "Semantic Search", "description",
				"Search relevant document chunks.");
	}

	@Override
	public A2aTaskResponse execute(String taskId, A2aTaskRequest request, String sanitizedInput, User user) {
		SearchResultDto search = ragService.searchSimilarChunks(
				SearchRequestDto.builder().query(sanitizedInput).documentId(request.documentId()).build(), user);
		return new A2aTaskResponse(taskId, "COMPLETED", skillId(), AGENT_NAME,
				"Found " + search.getTotalMatches() + " matching chunk(s).", request.conversationId(),
				search.getMatches(), Map.of("totalMatches", search.getTotalMatches()));
	}


	public SemanticSearchSkillHandler(RagService ragService) {
		this.ragService = ragService;
	}
}
