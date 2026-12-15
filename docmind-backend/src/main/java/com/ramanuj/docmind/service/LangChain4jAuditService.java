package com.ramanuj.docmind.service;

import java.util.List;
import java.util.UUID;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.User;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
/**
 * {@link DocumentAuditService} implementation backed by LangChain4j {@link DocumentAuditAgent} 
 * and DocMind's existing retrieval & guardrail pipeline.
 */
@Service
public class LangChain4jAuditService implements DocumentAuditService {

	private final DocumentRetrievalPipeline documentRetrievalPipeline;
	private final RagContextAssembler ragContextAssembler;
	private final GuardrailService guardrailService;
	private final DocumentAuditAgent documentAuditAgent;

	@Override
	@Retry(name = "llmCall")
	@RateLimiter(name = "llmApi")
	public StructuredAuditDto auditDocument(UUID documentId, String focus, User user) {
		String sanitizedFocus = guardrailService.validateAndSanitizeInput(focus);
		List<Document> chunks = documentRetrievalPipeline.retrieveRelevantDocuments(
				sanitizedFocus, documentId, null, null, user, null);
		if (!guardrailService.hasSufficientRetrievalContext(chunks, documentId)) {
			return new StructuredAuditDto(
					GuardrailService.EMPTY_DOC_CONTEXT_REFUSAL, "LOW", List.of(), List.of());
		}
		String context = ragContextAssembler.buildContextString(chunks);
		return documentAuditAgent.auditDocument(sanitizedFocus, context);
	}


	public LangChain4jAuditService(DocumentRetrievalPipeline documentRetrievalPipeline, RagContextAssembler ragContextAssembler, GuardrailService guardrailService, DocumentAuditAgent documentAuditAgent) {
		this.documentRetrievalPipeline = documentRetrievalPipeline;
		this.ragContextAssembler = ragContextAssembler;
		this.guardrailService = guardrailService;
		this.documentAuditAgent = documentAuditAgent;
	}
}