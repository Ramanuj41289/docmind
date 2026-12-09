package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;

/**
 * Counts tokens and trims retrieved chunks to fit within a prompt token budget.
 */
public interface TokenBudgetManager {

	int countTokens(String text);

	List<Document> fitWithinBudget(List<Document> docs, int maxContextTokens);
}
