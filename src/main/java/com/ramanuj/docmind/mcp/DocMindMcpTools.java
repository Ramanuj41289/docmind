package com.ramanuj.docmind.mcp;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.ChatRequestDto;
import com.ramanuj.docmind.dto.ChatResponseDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.SearchRequestDto;
import com.ramanuj.docmind.dto.SearchResultDto;
import com.ramanuj.docmind.entity.DocumentMetadata;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.GuardrailViolationException;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
import com.ramanuj.docmind.service.ConversationService;
import com.ramanuj.docmind.service.GuardrailService;
import com.ramanuj.docmind.service.RagService;

@Component
public class DocMindMcpTools {

	private final DocumentMetadataRepository documentMetadataRepository;
	private final RagService ragService;
	private final ConversationService conversationService;
	private final GuardrailService guardrailService;

	public DocMindMcpTools(
			DocumentMetadataRepository documentMetadataRepository,
			@Lazy RagService ragService,
			@Lazy ConversationService conversationService,
			GuardrailService guardrailService) {
		this.documentMetadataRepository = documentMetadataRepository;
		this.ragService = ragService;
		this.conversationService = conversationService;
		this.guardrailService = guardrailService;
	}

	@Tool(name = "list_documents", description = "List uploaded documents belonging to the authenticated DocMind user.")
	public List<Map<String, Object>> listDocuments() {
		requireToolAllowed("list_documents");
		User user = requireAuthenticatedUser();
		List<DocumentMetadata> docs = documentMetadataRepository.findByUserOrderByCreatedAtDesc(user);
		return docs.stream().map(doc -> {
			Map<String, Object> item = new LinkedHashMap<>();
			item.put("id", doc.getId() != null ? doc.getId().toString() : null);
			item.put("filename", doc.getFilename());
			item.put("status", doc.getStatus() != null ? doc.getStatus().name() : null);
			item.put("totalChunks", doc.getTotalChunks());
			return item;
		}).toList();
	}

	@Tool(name = "search_documents", description = "Perform semantic similarity search across indexed document chunks.")
	public SearchResultDto searchDocuments(
			@ToolParam(description = "Natural-language search query") String query,
			@ToolParam(description = "Optional UUID of a specific document", required = false) String documentId,
			@ToolParam(description = "Maximum number of chunks (1-50)", required = false) Integer topK) {
		requireToolAllowed("search_documents");
		User user = requireAuthenticatedUser();
		UUID parsedDocId = parseOptionalUuid(documentId);
		String safeQuery = guardrailService.validateAndSanitizeInput(query);
		SearchRequestDto req = SearchRequestDto.builder()
				.query(safeQuery)
				.documentId(parsedDocId)
				.topK(topK)
				.build();
		return ragService.searchSimilarChunks(req, user);
	}

	@Tool(name = "ask_docmind", description = "Ask a grounded question against the user's documents with citations and guardrails.")
	public ChatResponseDto askDocmind(
			@ToolParam(description = "Question to answer from uploaded documents") String question,
			@ToolParam(description = "Optional conversation ID for follow-up context", required = false) String conversationId,
			@ToolParam(description = "Optional UUID of a specific document", required = false) String documentId) {
		requireToolAllowed("ask_docmind");
		User user = requireAuthenticatedUser();
		UUID parsedDocId = parseOptionalUuid(documentId);
		ChatRequestDto req = ChatRequestDto.builder()
				.question(question)
				.conversationId(conversationId)
				.documentId(parsedDocId)
				.build();
		return ragService.askQuestion(req, user);
	}

	@Tool(name = "compact_conversation", description = "Summarize older messages in a conversation while keeping recent turns intact.")
	public CompactConversationResponseDto compactConversation(
			@ToolParam(description = "Conversation ID to compact") String conversationId) {
		requireToolAllowed("compact_conversation");
		User user = requireAuthenticatedUser();
		return conversationService.compactConversation(conversationId, user);
	}

	private void requireToolAllowed(String toolName) {
		if (!guardrailService.isToolAllowed(toolName)) {
			throw new GuardrailViolationException("MCP tool is not in allowlist: " + toolName);
		}
	}

	private User requireAuthenticatedUser() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.getPrincipal() instanceof User user) {
			return user;
		}
		throw new AccessDeniedException("Authenticated user is required for MCP tool execution");
	}

	private UUID parseOptionalUuid(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		return UUID.fromString(raw.trim());
	}
}
