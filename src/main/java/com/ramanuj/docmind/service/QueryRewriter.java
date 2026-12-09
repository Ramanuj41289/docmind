package com.ramanuj.docmind.service;

/**
 * Rewrites conversational follow-up questions into standalone retrieval queries.
 */
public interface QueryRewriter {

	String rewriteForRetrieval(String question, String recentSummary);
}
