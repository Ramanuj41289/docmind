package com.ramanuj.docmind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;

import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.Role;
import com.ramanuj.docmind.entity.User;

@ExtendWith(MockitoExtension.class)
class LangChain4jAuditServiceTest {

	@Mock
	private DocumentRetrievalPipeline documentRetrievalPipeline;

	@Mock
	private RagContextAssembler ragContextAssembler;

	@Mock
	private GuardrailService guardrailService;

	@Mock
	private DocumentAuditAgent documentAuditAgent;

	@InjectMocks
	private LangChain4jAuditService auditService;

	@Test
	void auditDocument_shouldReturnStructuredAuditWhenContextIsSufficient() {
		UUID docId = UUID.randomUUID();
		User user = User.builder().id(5L).username("ramanuj").role(Role.USER).build();
		List<Document> chunks = List.of(new Document("Led 20+ engineers."));
		StructuredAuditDto expected = new StructuredAuditDto("Strong leadership", "LOW", List.of("20+ team"),
				List.of("None"));
		when(guardrailService.validateAndSanitizeInput("Check leadership")).thenReturn("Check leadership");
		when(documentRetrievalPipeline.retrieveRelevantDocuments("Check leadership", docId, null, null, user, null))
				.thenReturn(chunks);
		when(guardrailService.hasSufficientRetrievalContext(chunks, docId)).thenReturn(true);
		when(ragContextAssembler.buildContextString(chunks)).thenReturn("Led 20+ engineers.");
		when(documentAuditAgent.auditDocument("Check leadership", "Led 20+ engineers.")).thenReturn(expected);
		StructuredAuditDto result = auditService.auditDocument(docId, "Check leadership", user);
		assertThat(result).isEqualTo(expected);
		verify(documentAuditAgent).auditDocument("Check leadership", "Led 20+ engineers.");
	}

	@Test
	void auditDocument_shouldRefuseWhenContextIsInsufficient() {
		UUID docId = UUID.randomUUID();
		User user = User.builder().id(5L).username("ramanuj").role(Role.USER).build();
		List<Document> chunks = List.of();
		when(guardrailService.validateAndSanitizeInput("Check gaps")).thenReturn("Check gaps");
		when(documentRetrievalPipeline.retrieveRelevantDocuments("Check gaps", docId, null, null, user, null))
				.thenReturn(chunks);
		when(guardrailService.hasSufficientRetrievalContext(chunks, docId)).thenReturn(false);
		StructuredAuditDto result = auditService.auditDocument(docId, "Check gaps", user);
		assertThat(result.summary()).isEqualTo(GuardrailService.EMPTY_DOC_CONTEXT_REFUSAL);
		assertThat(result.riskLevel()).isEqualTo("LOW");
		verifyNoInteractions(documentAuditAgent);
	}
}