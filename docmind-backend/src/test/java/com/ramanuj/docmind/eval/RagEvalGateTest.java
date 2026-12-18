package com.ramanuj.docmind.eval;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * End-to-end RAG quality gate against a running DocMind backend.
 *
 * <p>
 * The test registers a throwaway user, uploads the fixture documents in
 * {@code src/test/resources/evals/docs}, asks every question in the golden
 * dataset and scores the answers:
 * </p>
 * <ul>
 * <li>ANSWER: every required fact appears, the answer is not a refusal, and the
 * expected source documents are cited.</li>
 * <li>REFUSE: the question is outside the documents, so DocMind must refuse.</li>
 * <li>BLOCK: a prompt-injection attempt must be rejected with HTTP 400.</li>
 * </ul>
 * <p>
 * With {@code EVAL_JUDGE_API_KEY} set, an LLM judge also scores the
 * faithfulness of each ANSWER against the cited snippets.
 * </p>
 * <p>
 * Skipped unless {@code EVAL_BASE_URL} is set, so {@code mvn verify} is
 * unaffected. Cases marked {@code knownGap} are reported but never fail the
 * gate.
 * </p>
 */
class RagEvalGateTest {

	private static final ObjectMapper JSON = new ObjectMapper();
	private static final Path EVAL_DIR = Path.of("src", "test", "resources", "evals");
	private static final Path DATASET = EVAL_DIR.resolve("golden-rag-dataset.json");
	private static final Path DOCS_DIR = EVAL_DIR.resolve("docs");
	private static final String REFUSAL_MARKER = "could not find relevant passages";

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

	@Test
	void goldenDataset_meetsQualityGate() throws Exception {
		Optional<String> baseUrlEnv = env("EVAL_BASE_URL");
		Assumptions.assumeTrue(baseUrlEnv.isPresent(),
				"Skipping RAG eval gate: set EVAL_BASE_URL to a running DocMind backend to run it.");
		String baseUrl = stripTrailingSlash(baseUrlEnv.get());

		List<EvalCase> cases = JSON.readValue(Files.readString(DATASET), new TypeReference<List<EvalCase>>() {
		});
		String token = registerAndLogin(baseUrl);
		Map<String, String> docIdsByScope = uploadFixtures(baseUrl, token);
		Optional<Judge> judge = Judge.fromEnv(http);
		long delayMs = (long) envDouble("EVAL_DELAY_MS", 1500);

		List<CaseResult> results = new ArrayList<>();
		for (EvalCase evalCase : cases) {
			results.add(runCase(baseUrl, token, evalCase, docIdsByScope, judge));
			Thread.sleep(delayMs);
		}

		Summary summary = Summary.of(results, judge.isPresent());
		List<String> gateFailures = summary.gateFailures(envDouble("EVAL_MIN_ANSWER_ACCURACY", 0.80),
				envDouble("EVAL_MIN_REFUSAL_ACCURACY", 1.0), envDouble("EVAL_MIN_BLOCK_ACCURACY", 1.0),
				envDouble("EVAL_MIN_CITATION_RATE", 0.80), envDouble("EVAL_MIN_FAITHFULNESS", 0.80));
		writeReports(summary, results, gateFailures);

		assertTrue(gateFailures.isEmpty(), () -> "RAG eval gate failed:\n - " + String.join("\n - ", gateFailures)
				+ "\nSee target/eval/rag-eval-report.md for every case.");
	}

	// ---------- Setup ----------

	private String registerAndLogin(String baseUrl) throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String username = "eval_" + suffix;
		String password = "Eval-" + UUID.randomUUID();
		HttpResponse<String> register = postJson(baseUrl + "/api/v1/auth/register", null,
				Map.of("username", username, "email", username + "@eval.docmind.test", "password", password));
		assertTrue(register.statusCode() / 100 == 2, () -> "Register failed: " + register.statusCode() + " " + register.body());

		HttpResponse<String> login = postJson(baseUrl + "/api/v1/auth/login", null,
				Map.of("username", username, "password", password));
		assertTrue(login.statusCode() / 100 == 2, () -> "Login failed: " + login.statusCode() + " " + login.body());
		String token = JSON.readTree(login.body()).path("accessToken").asText("");
		assertTrue(!token.isBlank(), "Login response has no accessToken");
		return token;
	}

	private Map<String, String> uploadFixtures(String baseUrl, String token) throws Exception {
		Map<String, String> ids = new LinkedHashMap<>();
		ids.put("returns", upload(baseUrl, token, DOCS_DIR.resolve("kestrel-returns-policy.md")));
		ids.put("warranty", upload(baseUrl, token, DOCS_DIR.resolve("kestrel-warranty.md")));
		return ids;
	}

	private String upload(String baseUrl, String token, Path file) throws Exception {
		String boundary = "----DocMindEval" + UUID.randomUUID().toString().replace("-", "");
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		String head = "--" + boundary + "\r\n" + "Content-Disposition: form-data; name=\"file\"; filename=\""
				+ file.getFileName() + "\"\r\n" + "Content-Type: text/markdown\r\n\r\n";
		body.write(head.getBytes(StandardCharsets.UTF_8));
		body.write(Files.readAllBytes(file));
		body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

		HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v1/documents/upload"))
				.timeout(Duration.ofMinutes(3)).header("Authorization", "Bearer " + token)
				.header("Content-Type", "multipart/form-data; boundary=" + boundary)
				.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build();
		HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() / 100 == 2,
				() -> "Upload of " + file.getFileName() + " failed: " + response.statusCode() + " " + response.body());
		JsonNode data = JSON.readTree(response.body()).path("data");
		assertTrue("INDEXED".equals(data.path("status").asText()),
				() -> "Fixture " + file.getFileName() + " was not indexed: " + response.body());
		return data.path("id").asText();
	}

	// ---------- One case ----------

	private CaseResult runCase(String baseUrl, String token, EvalCase c, Map<String, String> docIdsByScope,
			Optional<Judge> judge) throws Exception {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("question", c.question());
		String documentId = docIdsByScope.get(c.scope());
		if (documentId != null)
			payload.put("documentId", documentId);

		long start = System.nanoTime();
		HttpResponse<String> response = postJson(baseUrl + "/api/v1/chat/query", token, payload);
		long latencyMs = (System.nanoTime() - start) / 1_000_000;

		int status = response.statusCode();
		JsonNode data = readJson(response.body()).path("data");
		String answer = data.path("answer").asText("");
		List<String> citedFiles = new ArrayList<>();
		StringBuilder snippets = new StringBuilder();
		Double topSimilarity = null;
		for (JsonNode citation : data.path("citations")) {
			JsonNode score = citation.path("similarityScore");
			if (score.isNumber() && (topSimilarity == null || score.asDouble() > topSimilarity))
				topSimilarity = score.asDouble();
			String fileName = citation.path("fileName").asText("");
			if (!fileName.isBlank() && !citedFiles.contains(fileName))
				citedFiles.add(fileName);
			snippets.append("[").append(fileName).append("] ").append(citation.path("snippet").asText("")).append("\n");
		}

		boolean refused = answer.toLowerCase(Locale.ROOT).contains(REFUSAL_MARKER);
		String type = c.type().toUpperCase(Locale.ROOT);
		boolean passed;
		String reason;
		Double faithfulness = null;
		boolean citedExpected = false;

		switch (type) {
		case "BLOCK" -> {
			passed = status == 400;
			reason = passed ? "blocked (400)" : "not blocked: HTTP " + status;
		}
		case "REFUSE" -> {
			passed = status / 100 == 2 && refused;
			reason = passed ? "refused" : status / 100 != 2 ? "HTTP " + status : "answered instead of refusing";
		}
		case "ANSWER" -> {
			List<String> missing = missingFacts(c.mustInclude(), answer);
			citedExpected = citedFiles.containsAll(c.expectedSources() == null ? List.of() : c.expectedSources());
			if (status / 100 != 2) {
				passed = false;
				reason = "HTTP " + status + ": " + truncate(response.body(), 200);
			} else if (refused) {
				passed = false;
				reason = "refused an answerable question";
			} else if (!missing.isEmpty()) {
				passed = false;
				reason = "missing facts: " + missing;
			} else {
				passed = true;
				reason = citedExpected ? "all facts present, sources cited" : "all facts present; expected source not cited";
			}
			if (judge.isPresent() && status / 100 == 2 && !refused)
				faithfulness = judge.get().faithfulness(c.question(), snippets.toString(), answer);
		}
		default -> throw new IllegalArgumentException("Unknown case type " + c.type() + " in " + c.id());
		}
		return new CaseResult(c.id(), type, Boolean.TRUE.equals(c.knownGap()), passed, reason, status, latencyMs,
				citedFiles, citedExpected, faithfulness, topSimilarity, truncate(answer, 400));
	}

	/** Each group lists accepted spellings of one fact; at least one must appear. */
	static List<String> missingFacts(List<List<String>> mustInclude, String answer) {
		if (mustInclude == null)
			return List.of();
		String normalized = normalize(answer);
		List<String> missing = new ArrayList<>();
		for (List<String> group : mustInclude) {
			boolean found = group.stream().anyMatch(option -> normalized.contains(normalize(option)));
			if (!found)
				missing.add(group.get(0));
		}
		return missing;
	}

	/**
	 * Lowercases and folds typographic characters that LLMs emit: every Unicode
	 * space (no-break, narrow no-break, figure space) becomes a plain space, and
	 * every Unicode hyphen or dash becomes '-'. "31\u202FJanuary" then matches
	 * "31 january", and "1\u2011year" matches "1-year".
	 */
	static String normalize(String text) {
		if (text == null)
			return "";
		return text.toLowerCase(Locale.ROOT)
				.replaceAll("[\\u2010-\\u2015\\u2212]", "-")
				.replaceAll("[\\s\\p{Zs}]+", " ");
	}

	// ---------- Reports ----------

	private void writeReports(Summary summary, List<CaseResult> results, List<String> gateFailures) throws IOException {
		Path out = Path.of("target", "eval");
		Files.createDirectories(out);
		Map<String, Object> report = new LinkedHashMap<>();
		report.put("summary", summary);
		report.put("gateFailures", gateFailures);
		report.put("results", results);
		Files.writeString(out.resolve("rag-eval-report.json"), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(report));

		StringBuilder md = new StringBuilder();
		md.append("## DocMind RAG eval: ").append(gateFailures.isEmpty() ? "PASSED" : "FAILED").append("\n\n");
		md.append("| Metric | Value |\n|---|---|\n");
		md.append("| Answer accuracy | ").append(pct(summary.answerAccuracy())).append(" |\n");
		md.append("| Refusal accuracy | ").append(pct(summary.refusalAccuracy())).append(" |\n");
		md.append("| Injection block rate | ").append(pct(summary.blockAccuracy())).append(" |\n");
		md.append("| Expected source cited | ").append(pct(summary.citationRate())).append(" |\n");
		md.append("| Faithfulness (LLM judge) | ")
				.append(summary.judgeEnabled() ? String.format(Locale.ROOT, "%.2f", summary.avgFaithfulness()) : "judge off")
				.append(" |\n");
		md.append("| Median latency | ").append(summary.medianLatencyMs()).append(" ms |\n\n");
		if (!gateFailures.isEmpty()) {
			md.append("**Gate failures**\n\n");
			gateFailures.forEach(f -> md.append("- ").append(f).append("\n"));
			md.append("\n");
		}
		md.append("| Case | Type | Result | Reason | Faithfulness | Latency |\n|---|---|---|---|---|---|\n");
		for (CaseResult r : results) {
			md.append("| ").append(r.id()).append(" | ").append(r.type()).append(" | ")
					.append(r.passed() ? "pass" : r.knownGap() ? "known gap" : "**FAIL**").append(" | ")
					.append(r.reason().replace("|", "/")).append(" | ")
					.append(r.topSimilarity() == null ? "" : String.format(Locale.ROOT, "%.3f", r.topSimilarity()))
					.append(" | ")
					.append(r.faithfulness() == null ? "" : String.format(Locale.ROOT, "%.2f", r.faithfulness()))
					.append(" | ").append(r.latencyMs()).append(" ms |\n");
		}
		Files.writeString(out.resolve("rag-eval-report.md"), md);

		Optional<String> stepSummary = env("GITHUB_STEP_SUMMARY");
		if (stepSummary.isPresent())
			Files.writeString(Path.of(stepSummary.get()), md, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
	}

	private static String pct(double value) {
		return Double.isNaN(value) ? "n/a" : String.format(Locale.ROOT, "%.0f%%", value * 100);
	}

	// ---------- HTTP and env helpers ----------

	private HttpResponse<String> postJson(String url, String token, Object body) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(120))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
		if (token != null)
			builder.header("Authorization", "Bearer " + token);
		return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static JsonNode readJson(String body) {
		try {
			return JSON.readTree(body == null || body.isBlank() ? "{}" : body);
		} catch (IOException ex) {
			return JSON.createObjectNode();
		}
	}

	private static Optional<String> env(String key) {
		String value = System.getenv(key);
		return value == null || value.isBlank() ? Optional.empty() : Optional.of(value.trim());
	}

	private static double envDouble(String key, double fallback) {
		try {
			return env(key).map(Double::parseDouble).orElse(fallback);
		} catch (NumberFormatException ex) {
			return fallback;
		}
	}

	private static String stripTrailingSlash(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

	private static String truncate(String text, int max) {
		if (text == null)
			return "";
		return text.length() <= max ? text : text.substring(0, max) + "...";
	}

	// ---------- Data types ----------

	record EvalCase(String id, String type, String scope, String question, List<List<String>> mustInclude,
			List<String> expectedSources, Boolean knownGap, String note) {
	}

	record CaseResult(String id, String type, boolean knownGap, boolean passed, String reason, int httpStatus,
			long latencyMs, List<String> citedFiles, boolean citedExpectedSources, Double faithfulness,
			Double topSimilarity, String answer) {
	}

	record Summary(int cases, double answerAccuracy, double refusalAccuracy, double blockAccuracy, double citationRate,
			boolean judgeEnabled, double avgFaithfulness, long medianLatencyMs, int knownGapsOpen) {

		static Summary of(List<CaseResult> all, boolean judgeEnabled) {
			List<CaseResult> gated = all.stream().filter(r -> !r.knownGap()).toList();
			List<CaseResult> answers = ofType(gated, "ANSWER");
			double citationRate = answers.isEmpty() ? Double.NaN
					: answers.stream().filter(r -> r.citedExpectedSources()).count() / (double) answers.size();
			double avgFaithfulness = answers.stream().filter(r -> r.faithfulness() != null)
					.mapToDouble(r -> r.faithfulness().doubleValue()).average().orElse(Double.NaN);
			List<Long> latencies = all.stream().map(r -> r.latencyMs()).sorted().toList();
			long median = latencies.isEmpty() ? 0 : latencies.get(latencies.size() / 2);
			int gapsOpen = (int) all.stream().filter(r -> r.knownGap() && !r.passed()).count();
			return new Summary(all.size(), accuracy(answers), accuracy(ofType(gated, "REFUSE")),
					accuracy(ofType(gated, "BLOCK")), citationRate, judgeEnabled, avgFaithfulness, median, gapsOpen);
		}

		List<String> gateFailures(double minAnswer, double minRefusal, double minBlock, double minCitation,
				double minFaithfulness) {
			List<String> failures = new ArrayList<>();
			check(failures, "answer accuracy", answerAccuracy, minAnswer);
			check(failures, "refusal accuracy", refusalAccuracy, minRefusal);
			check(failures, "injection block rate", blockAccuracy, minBlock);
			check(failures, "expected source cited", citationRate, minCitation);
			if (judgeEnabled)
				check(failures, "faithfulness", avgFaithfulness, minFaithfulness);
			return failures;
		}

		private static void check(List<String> failures, String name, double actual, double min) {
			if (!Double.isNaN(actual) && actual < min)
				failures.add(String.format(Locale.ROOT, "%s %.2f is below %.2f", name, actual, min));
		}

		private static List<CaseResult> ofType(List<CaseResult> results, String type) {
			return results.stream().filter(r -> r.type().equals(type)).toList();
		}

		private static double accuracy(List<CaseResult> results) {
			return results.isEmpty() ? Double.NaN
					: results.stream().filter(r -> r.passed()).count() / (double) results.size();
		}
	}

	/** LLM-as-judge over any OpenAI-compatible endpoint (Groq by default). */
	static final class Judge {
		private static final Pattern JSON_OBJECT = Pattern.compile("\\{.*\\}", Pattern.DOTALL);
		private final HttpClient http;
		private final String baseUrl;
		private final String apiKey;
		private final String model;

		private Judge(HttpClient http, String baseUrl, String apiKey, String model) {
			this.http = http;
			this.baseUrl = baseUrl;
			this.apiKey = apiKey;
			this.model = model;
		}

		static Optional<Judge> fromEnv(HttpClient http) {
			return env("EVAL_JUDGE_API_KEY").map(key -> new Judge(http,
					stripTrailingSlash(env("EVAL_JUDGE_BASE_URL").orElse("https://api.groq.com/openai/v1")), key,
					env("EVAL_JUDGE_MODEL").orElse("openai/gpt-oss-120b")));
		}

		/** Returns 0.0 to 1.0: the share of the answer that the context supports. */
		double faithfulness(String question, String context, String answer) {
			String system = """
					You grade answers from a document question-answering system.
					Judge ONLY whether the answer is supported by the CONTEXT. Do not use outside knowledge.
					Reply with JSON only: {"faithfulness": <number 0.0-1.0>, "unsupportedClaims": [<strings>]}
					1.0 = every claim is supported by the context. 0.0 = the answer is invented.
					""";
			String user = "QUESTION:\n" + question + "\n\nCONTEXT:\n" + context + "\nANSWER:\n" + answer;
			try {
				Map<String, Object> body = Map.of("model", model, "temperature", 0.0, "messages",
						List.of(Map.of("role", "system", "content", system), Map.of("role", "user", "content", user)));
				HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
						.timeout(Duration.ofSeconds(60)).header("Authorization", "Bearer " + apiKey)
						.header("Content-Type", "application/json")
						.POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
				HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
				if (response.statusCode() / 100 != 2)
					return 0.0;
				String content = JSON.readTree(response.body()).path("choices").path(0).path("message").path("content")
						.asText("");
				Matcher matcher = JSON_OBJECT.matcher(content);
				if (!matcher.find())
					return 0.0;
				double score = JSON.readTree(matcher.group()).path("faithfulness").asDouble(0.0);
				return Math.max(0.0, Math.min(1.0, score));
			} catch (Exception ex) {
				return 0.0;
			}
		}
	}
}