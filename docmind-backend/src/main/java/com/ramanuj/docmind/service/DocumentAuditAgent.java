package com.ramanuj.docmind.service;

import com.ramanuj.docmind.dto.StructuredAuditDto;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * Declarative LangChain4j AI Service for structured document auditing.
 */
public interface DocumentAuditAgent {

	@SystemMessage("""
			You are DocMind's document audit agent.
			Analyze ONLY the provided document excerpts and produce a structured audit.
			Classify riskLevel strictly as LOW, MEDIUM, or HIGH.
			List concrete keyFindings and actionable recommendedActions.
			""")
	@UserMessage("""
			Audit focus: {{focus}}

			Document context:
			{{context}}
			""")
	StructuredAuditDto auditDocument(@V("focus") String focus, @V("context") String context);
}