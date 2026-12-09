package com.ramanuj.docmind.service;

/**
 * Selects an appropriate LLM tier for a query based on complexity and context size.
 */
public interface ModelRouter {

	String selectModelTier(String question, int retrievedChunkCount);
}
