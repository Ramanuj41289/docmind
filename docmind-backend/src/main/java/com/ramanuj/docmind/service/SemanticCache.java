package com.ramanuj.docmind.service;

import java.util.Optional;
import java.util.UUID;

import com.ramanuj.docmind.dto.ChatResponseDto;

/**
 * Caches grounded RAG answers scoped by user and document to reduce latency and
 * LLM cost.
 */
public interface SemanticCache {
	Optional<String> get(Long userId, UUID documentId, String question);
	void put(Long userId, UUID documentId, String question, String answer);

	default Optional<ChatResponseDto> getResponse(Long userId, UUID documentId, String question) {
		return get(userId, documentId, question).map(answer -> ChatResponseDto.builder().answer(answer).build());
	}

	default void putResponse(Long userId, UUID documentId, String question, ChatResponseDto response) {
		if (response != null) 
			put(userId, documentId, question, response.getAnswer());
	}

}