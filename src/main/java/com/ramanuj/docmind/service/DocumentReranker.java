package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;

/**
 * Reranks candidate chunks for relevance before context assembly.
 */
public interface DocumentReranker {

	List<Document> rerank(String query, List<Document> candidates, int topK);
}
