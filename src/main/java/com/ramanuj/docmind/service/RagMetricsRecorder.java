package com.ramanuj.docmind.service;

/**
 * Records observability metrics for RAG chat, caching, and token usage.
 */
public interface RagMetricsRecorder {

	void recordRagRequest(String mode, String modelTier, long durationMs, int retrievedChunks);

	void recordCacheLookup(boolean hit);

	void recordTokenCount(String direction, int tokens);
}