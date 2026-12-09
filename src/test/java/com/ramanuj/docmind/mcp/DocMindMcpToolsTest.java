package com.ramanuj.docmind.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.dto.ChatRequestDto;
import com.ramanuj.docmind.dto.ChatResponseDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.DocumentMetadataDto;
import com.ramanuj.docmind.dto.SearchRequestDto;
import com.ramanuj.docmind.dto.SearchResultDto;
import com.ramanuj.docmind.entity.DocumentStatus;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.GuardrailViolationException;
import com.ramanuj.docmind.service.ConversationCompactionService;
import com.ramanuj.docmind.service.DocumentMetadataService;
import com.ramanuj.docmind.service.GuardrailService;
import com.ramanuj.docmind.service.RagService;

@ExtendWith(MockitoExtension.class)
class DocMindMcpToolsTest {

	@Mock
	private DocumentMetadataService documentMetadataService;

	@Mock
	private RagService ragService;

	@Mock
	private ConversationCompactionService conversationCompactionService;

	private AppProperties appProperties;
	private GuardrailService guardrailService;
	private DocMindMcpTools mcpTools;
	private User user;

	@BeforeEach
	void setUp() {
		appProperties = new AppProperties();
		guardrailService = new GuardrailService(appProperties);
		mcpTools = new DocMindMcpTools(documentMetadataService, ragService, conversationCompactionService,
				guardrailService, new McpToolPolicyService(appProperties));

		user = User.builder().id(1L).username("ramanuj").email("ramanuj@example.com").password("pw").build();
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(user, null, List.of()));
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void listDocuments_shouldReturnUserDocuments() {
		UUID docId = UUID.randomUUID();
		DocumentMetadataDto doc = new DocumentMetadataDto();
		doc.setId(docId);
		doc.setFilename("report.pdf");
		doc.setStatus(DocumentStatus.INDEXED);
		doc.setTotalChunks(12);
		when(documentMetadataService.getAllDocuments(user)).thenReturn(List.of(doc));

		List<Map<String, Object>> result = mcpTools.listDocuments();
		assertEquals(1, result.size());
		assertEquals("report.pdf", result.get(0).get("filename"));
		assertEquals(docId.toString(), result.get(0).get("id"));
	}

	@Test
	void askDocmind_shouldDelegateToRagServiceWhenAllowed() {
		ChatResponseDto expected = ChatResponseDto.builder()
				.answer("Revenue grew 15%.")
				.conversationId("conv-1")
				.citations(List.of())
				.build();
		when(ragService.askQuestion(any(ChatRequestDto.class), eq(user))).thenReturn(expected);

		ChatResponseDto result = mcpTools.askDocmind("What was the revenue?", "conv-1", null);
		assertEquals("Revenue grew 15%.", result.getAnswer());
		verify(ragService).askQuestion(any(ChatRequestDto.class), eq(user));
	}

	@Test
	void searchAndCompact_shouldDelegateAndEnforceAllowlist() {
		when(ragService.searchSimilarChunks(any(SearchRequestDto.class), eq(user)))
				.thenReturn(SearchResultDto.builder().query("risks").totalMatches(0).matches(List.of()).build());
		assertEquals(0, mcpTools.searchDocuments("risks", null, 5).getTotalMatches());

		when(conversationCompactionService.compactConversation("conv-1", user))
				.thenReturn(new CompactConversationResponseDto("conv-1", "Summary", 5L, 2));
		assertEquals("Summary", mcpTools.compactConversation("conv-1").summary());

		appProperties.getMcp().setAllowedTools("list_documents");
		assertThrows(GuardrailViolationException.class, () -> mcpTools.askDocmind("Hello", null, null));
	}

	@Test
	void tools_shouldRejectUnauthenticatedContext() {
		SecurityContextHolder.clearContext();
		assertThrows(AccessDeniedException.class, () -> mcpTools.listDocuments());
	}
}
