package com.ramanuj.docmind.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.exception.VectorSearchException;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
/**
 * Default {@link DocumentRetrievalPipeline} orchestrating ownership validation,
 * query rewriting, dense + sparse hybrid search, reranking, and token budgeting.
 */
@Service
public class DocumentRetrievalPipelineService implements DocumentRetrievalPipeline {

	private static final Logger logger = LoggerFactory.getLogger(DocumentRetrievalPipelineService.class);
	private static final int MAX_CONTEXT_TOKENS = 3000;

	private final VectorStore vectorStore;
	private final AppProperties appProperties;
	private final DocumentMetadataRepository documentMetadataRepository;
	private final QueryRewriter queryRewriter;
	private final HybridSearch hybridSearch;
	private final DocumentReranker documentReranker;
	private final TokenBudgetManager tokenBudgetManager;

	@Override
	public List<Document> retrieveRelevantDocuments(String query, UUID documentId, Integer topK,
			Double similarityThreshold, User user, String compactedSummary) {
		if (user == null || user.getId() == null)
			throw new IllegalArgumentException("Authenticated user is required");

		if (documentId != null)
			documentMetadataRepository.findByIdAndUser(documentId, user)
					.orElseThrow(() -> new ResourceNotFoundException("Document not found"));

		int effectiveTopK = topK != null && topK > 0 ? Math.min(topK, 50) : appProperties.getRag().getTopK();
		double effectiveSimilarity = similarityThreshold != null && similarityThreshold > 0 ? similarityThreshold
				: appProperties.getRag().getSimilarityThreshold();
		String searchQuery = (queryRewriter != null && compactedSummary != null && !"None.".equals(compactedSummary))
				? queryRewriter.rewriteForRetrieval(query, compactedSummary)
				: query;

		SearchRequest.Builder search = SearchRequest.builder().query(searchQuery).topK(effectiveTopK);
		if (effectiveSimilarity > 0.0)
			search.similarityThreshold(effectiveSimilarity);

		FilterExpressionBuilder builder = new FilterExpressionBuilder();
		Filter.Expression filter = documentId == null
				? builder.eq("userId", user.getId().toString()).build()
				: builder.and(builder.eq("userId", user.getId().toString()),
						builder.eq("documentId", documentId.toString())).build();
		search.filterExpression(filter);

		try {
			List<Document> documents = vectorStore.similaritySearch(search.build());
			if (hybridSearch != null) {
				String docIdStr = documentId != null ? documentId.toString() : null;
				List<Document> sparse = hybridSearch.keywordSearch(searchQuery, user.getId(), docIdStr, effectiveTopK);
				documents = hybridSearch.reciprocalRankFusion(documents, sparse, Math.min(effectiveTopK * 2, 20));
			}
			if (documentReranker != null)
				documents = documentReranker.rerank(searchQuery, documents, effectiveTopK);
			if (tokenBudgetManager != null)
				documents = tokenBudgetManager.fitWithinBudget(documents, MAX_CONTEXT_TOKENS);
			logger.info("Retrieved {} chunks for userId={} documentId={}", documents.size(), user.getId(), documentId);
			return documents;
		} catch (Exception ex) {
			logger.error("Vector similarity search failed for userId={}", user.getId(), ex);
			throw new VectorSearchException("Vector search failed", ex);
		}
	}


	public DocumentRetrievalPipelineService(VectorStore vectorStore, AppProperties appProperties, DocumentMetadataRepository documentMetadataRepository, QueryRewriter queryRewriter, HybridSearch hybridSearch, DocumentReranker documentReranker, TokenBudgetManager tokenBudgetManager) {
		this.vectorStore = vectorStore;
		this.appProperties = appProperties;
		this.documentMetadataRepository = documentMetadataRepository;
		this.queryRewriter = queryRewriter;
		this.hybridSearch = hybridSearch;
		this.documentReranker = documentReranker;
		this.tokenBudgetManager = tokenBudgetManager;
	}
}
