package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;

/**
 * Combines sparse keyword search with dense vector search via rank fusion.
 */
public interface HybridSearch {

	List<Document> keywordSearch(String query, Long userId, String documentId, int limit);

	List<Document> reciprocalRankFusion(List<Document> dense, List<Document> sparse, int topK);
}
