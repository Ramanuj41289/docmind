package com.ramanuj.docmind.dto;

import java.util.List;

/**
 * Structured audit report produced by the LangChain4j
 * {@code DocumentAuditAgent}.
 */
public record StructuredAuditDto(String summary, String riskLevel, List<String> keyFindings,
		List<String> recommendedActions) {
}