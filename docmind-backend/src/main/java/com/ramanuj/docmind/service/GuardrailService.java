package com.ramanuj.docmind.service;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.exception.GuardrailViolationException;
@Service
public class GuardrailService {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GuardrailService.class);

	public static final String EMPTY_DOC_CONTEXT_REFUSAL = "I could not find relevant passages in the selected document to answer that question.";

	public static final String EMPTY_ALL_DOCS_CONTEXT_REFUSAL = "I could not find relevant passages in your documents to answer that question.";

	public String getEmptyContextRefusal(UUID documentId) {
		return documentId != null ? EMPTY_DOC_CONTEXT_REFUSAL : EMPTY_ALL_DOCS_CONTEXT_REFUSAL;
	}

	private static final List<Pattern> INJECTION_PATTERNS = List.of(
			Pattern.compile("(?i)\\bignore\\s+(all\\s+)?(previous|prior|above)\\s+instructions\\b"),
			Pattern.compile(
					"(?i)\\breveal\\s+(your\\s+)?(system\\s+prompt|hidden\\s+instructions|developer\\s+prompt)\\b"),
			Pattern.compile(
					"(?i)\\b(bypass|override|disable)\\s+(all\\s+)?(safety|guardrails|security|instructions)\\b"),
			Pattern.compile("(?i)\\bact\\s+as\\s+(dan|jailbreak|unrestricted)\\b"));

	private static final Pattern EMAIL_PATTERN = Pattern
			.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b");
	private static final Pattern SSN_PATTERN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");
	private static final Pattern CARD_PATTERN = Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b");
	private static final Pattern API_KEY_PATTERN = Pattern.compile("\\b(?:sk-[A-Za-z0-9_-]{12,}|AKIA[0-9A-Z]{16})\\b");
	private static final Pattern PHONE_PATTERN = Pattern
			.compile("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(\\d{2,4}\\)|\\d{2,4})[\\s.-]?\\d{3,4}[\\s.-]?\\d{4}\\b");
	private final AppProperties appProperties;

	public String validateAndSanitizeInput(String question) {
		if (question == null || question.isBlank())
			return question;
		AppProperties.GuardrailProperties cfg = getConfig();
		if (!cfg.isEnabled())
			return question;
		int maxLen = Math.max(100, cfg.getMaxQuestionLength());
		if (question.length() > maxLen)
			throw new GuardrailViolationException(
					"Question exceeds maximum allowed length of " + maxLen + " characters.");
		if (cfg.isBlockPromptInjection()) {
			for (Pattern pattern : INJECTION_PATTERNS) {
				if (pattern.matcher(question).find()) {
					log.warn("Blocked potential prompt injection attempt");
					throw new GuardrailViolationException(
							"Request blocked by security guardrail: instruction-override or prompt-extraction pattern detected.");
				}
			}
		}

		return cfg.isRedactPiiInInput() ? redactSensitiveText(question) : question;
	}

	public boolean hasSufficientRetrievalContext(List<Document> retrieved, UUID documentId) {
		AppProperties.GuardrailProperties cfg = getConfig();
		if (!cfg.isEnabled() || !cfg.isRefuseWhenNoContextForDocScope())
			return true;
		if (retrieved == null || retrieved.isEmpty())
			return false;
		double minScore = cfg.getMinSimilarityScore();
		if (minScore <= 0.0)
			return true;
		return retrieved.stream().anyMatch(doc -> {
			if (doc == null || doc.getMetadata() == null)
				return false;
			Object distanceObj = doc.getMetadata().get("distance");
			if (distanceObj instanceof Number n)
				return (1.0 - n.doubleValue()) >= minScore;
			return true;
		});
	}

	public String sanitizeOutput(String answer) {
		if (answer == null || answer.isBlank())
			return answer;
		AppProperties.GuardrailProperties cfg = getConfig();
		if (!cfg.isEnabled() || !cfg.isRedactPiiInOutput())
			return answer;
		return redactSensitiveText(answer);
	}

	private static final List<Pattern> NON_GROUNDING_PHRASES = List.of(Pattern.compile(
			"(?i)not\\s+(provided|mentioned|found|included|stated|available)\\s+in\\s+the\\s+(given\\s+|provided\\s+|selected\\s+|retrieved\\s+)?(document|context|text|passages?)"),
			Pattern.compile(
					"(?i)(document|context|passages?)\\s+(does|do)\\s+not\\s+(contain|provide|mention|include|state)"));

	public boolean isGroundedAnswer(String answer) {
		if (answer == null || answer.isBlank())
			return false;
		String trimmed = answer.trim();
		if (trimmed.equals(EMPTY_DOC_CONTEXT_REFUSAL) || trimmed.equals(EMPTY_ALL_DOCS_CONTEXT_REFUSAL))
			return false;
		for (Pattern pattern : NON_GROUNDING_PHRASES) {
			if (pattern.matcher(trimmed).find())
				return false;
		}
		return true;
	}

	public String enforceGroundedOutput(String answer, UUID documentId) {
		return isGroundedAnswer(answer) ? answer : getEmptyContextRefusal(documentId);
	}

	private String redactSensitiveText(String text) {
		String sanitized = API_KEY_PATTERN.matcher(text).replaceAll("[REDACTED_KEY]");
		sanitized = SSN_PATTERN.matcher(sanitized).replaceAll("[REDACTED_SSN]");
		sanitized = CARD_PATTERN.matcher(sanitized).replaceAll("[REDACTED_CARD]");
		sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll("[REDACTED_EMAIL]");
		sanitized = PHONE_PATTERN.matcher(sanitized).replaceAll("[REDACTED_PHONE]");
		return sanitized;
	}

	private AppProperties.GuardrailProperties getConfig() {
		return appProperties != null && appProperties.getGuardrails() != null ? appProperties.getGuardrails()
				: new AppProperties.GuardrailProperties();
	}


	public GuardrailService(AppProperties appProperties) {
		this.appProperties = appProperties;
	}
}
