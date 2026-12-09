package com.ramanuj.docmind.service;

import java.util.List;
import java.util.UUID;

import org.springframework.ai.document.Document;

import com.ramanuj.docmind.entity.User;

/**
 * Executes user-scoped document retrieval (ownership validation, query rewrite,
 * dense + sparse hybrid search, reranking, and token budgeting).
 */
public interface DocumentRetrievalPipeline {

	List<Document> retrieveRelevantDocuments(String query, UUID documentId, Integer topK,
			Double similarityThreshold, User user, String compactedSummary);
}
