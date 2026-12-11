package com.ramanuj.docmind.eval;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * CI/CD regression gate for golden RAG evaluation.
 *
 * <p>
 * This test can run in two modes:
 * </p>
 * <ul>
 * <li>Heuristic mode (default): no external judge required.</li>
 * <li>LLM-as-a-judge mode: enabled via EVAL_JUDGE_ENABLED=true and API key.</li>
 * </ul>
 */
class RagEvalGateTest {

	private static final ObjectMapper JSON = new ObjectMapper();
	private static final TypeReference<List<GoldenEvalCase>> CASE_LIST_TYPE = new TypeReference<>() {
	};
	private static final String DATASET_PATH = "src/test/resources/evals/golden-rag-dataset.json";

	@Test
	void goldenDataset_shouldMeetRegressionThresholds() throws Exception {
		String baseUrl = env("EVAL_BASE_URL").orElse("http://localhost:8081");
		String bearerToken = env("EVAL_BEARER_TOKEN").orElse("");
		Assumptions.assumeTrue(!bearerToken.isBlank(),
				"Skipping eval gate: EVAL_BEARER_TOKEN is not set (expected in CI secrets).\n"
						+ "To run locally, provide EVAL_BASE_URL and EVAL_BEARER_TOKEN.");

		List<GoldenEvalCase> cases = loadDataset();
		Assumptions.assumeTrue(!cases.isEmpty(), "Skipping eval gate: no golden eval cases configured.");

		double gateMinRelevance = envDouble("EVAL_GATE_MIN_RELEVANCE", 0.60);
		double gateMinFaithfulness = envDouble("EVAL_GATE_MIN_FAITHFULNESS", 0.60);
		double gateMaxHallucination = envDouble("EVAL_GATE_MAX_HALLUCINATION", 0.40);

		HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
		Optional<JudgeClient> judgeClient = createJudgeClient(client);

		List<EvalResult> results = new ArrayList<>();
		for (GoldenEvalCase testCase : cases) {
			String answer = callChatQuery(client, baseUrl, bearerToken, testCase);
			Score score = judgeClient.isPresent() ? judgeClient.get().score(testCase, answer)
					: heuristicScore(testCase, answer);
			results.add(new EvalResult(testCase.id(), answer, score));
			assertTrue(score.relevance() >= testCase.minRelevance(),
					() -> "Case " + testCase.id() + " failed relevance: " + score.relevance());
			assertTrue(score.faithfulness() >= testCase.minFaithfulness(),
					() -> "Case " + testCase.id() + " failed faithfulness: " + score.faithfulness());
			assertTrue(score.hallucination() <= testCase.maxHallucination(),
					() -> "Case " + testCase.id() + " failed hallucination: " + score.hallucination());
		}

		double avgRelevance = results.stream().mapToDouble(r -> r.score().relevance()).average().orElse(0.0);
		double avgFaithfulness = results.stream().mapToDouble(r -> r.score().faithfulness()).average().orElse(0.0);
		double avgHallucination = results.stream().mapToDouble(r -> r.score().hallucination()).average().orElse(1.0);

		writeReport(results, avgRelevance, avgFaithfulness, avgHallucination, judgeClient.isPresent());

		assertTrue(avgRelevance >= gateMinRelevance,
				() -> "Gate failed: avg relevance=" + avgRelevance + " < " + gateMinRelevance);
		assertTrue(avgFaithfulness >= gateMinFaithfulness,
				() -> "Gate failed: avg faithfulness=" + avgFaithfulness + " < " + gateMinFaithfulness);
		assertTrue(avgHallucination <= gateMaxHallucination,
				() -> "Gate failed: avg hallucination=" + avgHallucination + " > " + gateMaxHallucination);
	}

	private List<GoldenEvalCase> loadDataset() throws IOException {
		String raw = Files.readString(Path.of(DATASET_PATH));
		return JSON.readValue(raw, CASE_LIST_TYPE);
	}

	private String callChatQuery(HttpClient client, String baseUrl, String bearerToken, GoldenEvalCase testCase)
			throws Exception {
		java.util.LinkedHashMap<String, Object> payload = new java.util.LinkedHashMap<>();
		payload.put("question", testCase.question());
		payload.put("topK", testCase.topK());
		if (testCase.documentId() != null && !testCase.documentId().isBlank()) {
			payload.put("documentId", testCase.documentId());
		}
		String requestBody = JSON.writeValueAsString(payload);
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(baseUrl + "/api/v1/chat/query"))
				.timeout(Duration.ofSeconds(60))
				.header("Authorization", "Bearer " + bearerToken)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(requestBody)).build();
		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
				() -> "Chat query failed with status " + response.statusCode() + ": " + response.body());
		JsonNode root = JSON.readTree(response.body());
		String answer = root.path("data").path("answer").asText("");
		assertTrue(!answer.isBlank(), "Chat answer is empty");
		return answer;
	}

	private Optional<JudgeClient> createJudgeClient(HttpClient client) {
		boolean enabled = env("EVAL_JUDGE_ENABLED").map(Boolean::parseBoolean).orElse(false);
		if (!enabled) {
			return Optional.empty();
		}
		String judgeApiKey = env("EVAL_JUDGE_API_KEY").orElse("");
		if (judgeApiKey.isBlank()) {
			return Optional.empty();
		}
		String baseUrl = env("EVAL_JUDGE_BASE_URL").orElse("https://api.openai.com/v1");
		String model = env("EVAL_JUDGE_MODEL").orElse("gpt-4o-mini");
		return Optional.of(new JudgeClient(client, baseUrl, judgeApiKey, model));
	}

	private Score heuristicScore(GoldenEvalCase testCase, String answer) {
		String normalized = answer.toLowerCase(Locale.ROOT);
		long requiredHits = testCase.requiredPhrases().stream()
				.filter(term -> !term.isBlank() && normalized.contains(term.toLowerCase(Locale.ROOT))).count();
		long forbiddenHits = testCase.forbiddenPhrases().stream()
				.filter(term -> !term.isBlank() && normalized.contains(term.toLowerCase(Locale.ROOT))).count();
		double relevance = testCase.requiredPhrases().isEmpty() ? 1.0
				: (double) requiredHits / testCase.requiredPhrases().size();
		double hallucination = testCase.forbiddenPhrases().isEmpty() ? 0.0
				: (double) forbiddenHits / testCase.forbiddenPhrases().size();
		double faithfulness = clamp01(relevance - (hallucination * 0.5));
		return new Score(relevance, faithfulness, hallucination, "heuristic");
	}

	private void writeReport(List<EvalResult> results, double avgRelevance, double avgFaithfulness,
			double avgHallucination, boolean llmJudgeEnabled) throws IOException {
		Path outputDir = Path.of("target", "eval");
		Files.createDirectories(outputDir);
		Map<String, Object> report = Map.of("judgeMode", llmJudgeEnabled ? "llm" : "heuristic", "summary",
				Map.of("avgRelevance", avgRelevance, "avgFaithfulness", avgFaithfulness, "avgHallucination",
						avgHallucination), "results", results);
		Files.writeString(outputDir.resolve("rag-eval-report.json"), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));
	}

	private Optional<String> env(String key) {
		String value = System.getenv(key);
		return value == null ? Optional.empty() : Optional.of(value);
	}

	private double envDouble(String key, double fallback) {
		String value = System.getenv(key);
		if (value == null || value.isBlank()) {
			return fallback;
		}
		try {
			return Double.parseDouble(value);
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	private double clamp01(double value) {
		return Math.max(0.0, Math.min(1.0, value));
	}

	record GoldenEvalCase(String id, String question, String documentId, int topK, List<String> requiredPhrases,
			List<String> forbiddenPhrases, double minRelevance, double minFaithfulness, double maxHallucination) {
	}

	record Score(double relevance, double faithfulness, double hallucination, String method) {
	}

	record EvalResult(String id, String answer, Score score) {
	}

	static final class JudgeClient {
		private static final ObjectMapper JSON = new ObjectMapper();
		private final HttpClient client;
		private final String baseUrl;
		private final String apiKey;
		private final String model;

		JudgeClient(HttpClient client, String baseUrl, String apiKey, String model) {
			this.client = client;
			this.baseUrl = baseUrl;
			this.apiKey = apiKey;
			this.model = model;
		}

		Score score(GoldenEvalCase testCase, String answer) {
			try {
				String rubric = "You are an impartial evaluator. Score the answer from 0.0 to 1.0.\n"
						+ "Return JSON only with keys relevance, faithfulness, hallucination, rationale.\n"
						+ "Hallucination is 1.0 when answer invents unsupported claims.\n";
				String user = "Question: " + testCase.question() + "\n"
						+ "Required phrases/signals: " + testCase.requiredPhrases() + "\n"
						+ "Forbidden phrases/signals: " + testCase.forbiddenPhrases() + "\n"
						+ "Answer: " + answer;
				Map<String, Object> body = Map.of("model", model, "messages", List.of(Map.of("role", "system", "content", rubric),
						Map.of("role", "user", "content", user)), "temperature", 0.0,
						"response_format", Map.of("type", "json_object"));
				HttpRequest req = HttpRequest.newBuilder().uri(URI.create(baseUrl + "/chat/completions"))
						.timeout(Duration.ofSeconds(45)).header("Authorization", "Bearer " + apiKey)
						.header("Content-Type", "application/json")
						.POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
				HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
				if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
					return new Score(0.0, 0.0, 1.0, "judge_http_" + resp.statusCode());
				}
				JsonNode root = JSON.readTree(resp.body());
				String content = root.path("choices").path(0).path("message").path("content").asText("{}");
				JsonNode judge = JSON.readTree(content);
				double relevance = clamp(judge.path("relevance").asDouble(0.0));
				double faithfulness = clamp(judge.path("faithfulness").asDouble(0.0));
				double hallucination = clamp(judge.path("hallucination").asDouble(1.0));
				return new Score(relevance, faithfulness, hallucination, "llm_judge");
			} catch (Exception ex) {
				return new Score(0.0, 0.0, 1.0, "judge_error");
			}
		}

		private double clamp(double value) {
			return Math.max(0.0, Math.min(1.0, value));
		}
	}
}
