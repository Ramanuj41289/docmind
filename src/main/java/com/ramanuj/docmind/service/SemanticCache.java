package com.ramanuj.docmind.service;

import java.util.Optional;
import java.util.UUID;

/**
 * Caches grounded RAG answers scoped by user and document to reduce latency and LLM cost.
 */
public interface SemanticCache {

	Optional<String> get(Long userId, UUID documentId, String question);

	void put(Long userId, UUID documentId, String question, String answer);
}