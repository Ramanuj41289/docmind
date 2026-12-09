package com.ramanuj.docmind.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Fallback {@link SemanticCache} used when Redis caching is disabled.
 */
@Service
@ConditionalOnProperty(name = "app.cache.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpSemanticCacheService implements SemanticCache {

	@Override
	public Optional<String> get(Long userId, UUID documentId, String question) {
		return Optional.empty();
	}

	@Override
	public void put(Long userId, UUID documentId, String question, String answer) {
		// No-op when cache is disabled
	}
}