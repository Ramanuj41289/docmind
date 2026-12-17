package com.ramanuj.docmind.service;

import java.nio.charset.StandardCharsets;
import com.ramanuj.docmind.dto.ChatResponseDto;
import tools.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
/**
 * Upstash Redis-backed {@link SemanticCache} with normalized query keys and TTL expiration.
 */
@Service
@ConditionalOnProperty(name = "app.cache.enabled", havingValue = "true")
public class RedisSemanticCacheService implements SemanticCache {
	private static final Logger logger = LoggerFactory.getLogger(RedisSemanticCacheService.class);
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	@Value("${app.cache.ttl-minutes:60}")
	private long ttlMinutes;
	
	@Value("${app.ai.prompt-version:rag-system-v2}")
	private String promptVersion;

	@Value("${spring.ai.model.chat:default}")
	private String chatModel;

	@Override
	public Optional<String> get(Long userId, UUID documentId, String question) {
		try {
			String value = redisTemplate.opsForValue().get(buildKey(userId, documentId, question));
			return Optional.ofNullable(value);
		} catch (Exception ex) {
			logger.warn("Redis cache lookup failed, falling back to live RAG: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void put(Long userId, UUID documentId, String question, String answer) {
		if (answer == null || answer.isBlank()) 
			return;
		try {
			redisTemplate.opsForValue().set(buildKey(userId, documentId, question), answer,
					Duration.ofMinutes(ttlMinutes));
		} catch (Exception ex) {
			logger.warn("Redis cache write failed: {}", ex.getMessage());
		}
	}
	
	@Override
	public Optional<ChatResponseDto> getResponse(Long userId, UUID documentId, String question) {
		try {
			String json = redisTemplate.opsForValue().get(buildKey(userId, documentId, question));
			if (json == null || json.isBlank()) 
				return Optional.empty();
			return Optional.of(objectMapper.readValue(json, ChatResponseDto.class));
		} catch (Exception ex) {
			logger.warn("Redis cache response lookup failed, falling back to live RAG: {}", ex.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public void putResponse(Long userId, UUID documentId, String question, ChatResponseDto response) {
		if (response == null || response.getAnswer() == null || response.getAnswer().isBlank()) 
			return;
		try {
			String json = objectMapper.writeValueAsString(response);
			redisTemplate.opsForValue().set(buildKey(userId, documentId, question), json,
					Duration.ofMinutes(ttlMinutes));
		} catch (Exception ex) {
			logger.warn("Redis cache response write failed: {}", ex.getMessage());
		}
	}

	private String buildKey(Long userId, UUID documentId, String question) {
		String normalized = question == null ? "" : question.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
		String docScope = documentId != null ? documentId.toString() : "all";
		return "docmind:rag:%s:%s:%s:%s:%s".formatted(promptVersion, chatModel, userId, docScope, sha256(normalized));
	}

	private String sha256(String input) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (Exception ex) {
			return Integer.toHexString(input.hashCode());
		}
	}


	public RedisSemanticCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
		this.redisTemplate = redisTemplate;
		this.objectMapper = objectMapper;
	}
}