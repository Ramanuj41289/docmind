# DocMind Backend

Spring Boot + Spring AI backend for document ingestion, RAG chat, agent workflows, and production-oriented LLMOps gates.

## Milestone E (AI Eval Gate)

- Golden dataset: `src/test/resources/evals/golden-rag-dataset.json`
- Eval harness test: `src/test/java/com/ramanuj/docmind/eval/RagEvalGateTest.java`
- CI workflow: `.github/workflows/ci-llmops.yml`
- Eval docs: `src/test/resources/evals/README.md`

### Run eval gate locally (PowerShell)

```powershell
$env:EVAL_BASE_URL = "http://localhost:8081"
$env:EVAL_BEARER_TOKEN = "replace_me"
.\mvnw.cmd -Dtest=RagEvalGateTest test
```

Optional LLM-as-judge mode:

```powershell
$env:EVAL_JUDGE_ENABLED = "true"
$env:EVAL_JUDGE_BASE_URL = "https://api.openai.com/v1"
$env:EVAL_JUDGE_MODEL = "gpt-4o-mini"
$env:EVAL_JUDGE_API_KEY = "replace_me"
.\mvnw.cmd -Dtest=RagEvalGateTest test
```

## Milestone F (Deployment and LLMOps)

- Infra stack: `infra/docker-compose.yml`
- Prometheus config: `infra/prometheus/prometheus.yml`
- Infra/runbook docs: `infra/README.md`
- AI release metadata in actuator info: `src/main/java/com/ramanuj/docmind/config/ActuatorInfoConfig.java`

### Start and stop infra (PowerShell)

```powershell
docker compose -f infra/docker-compose.yml up -d --build
docker compose -f infra/docker-compose.yml down
```

## Helper script

Use `scripts/dev-llmops.ps1` for one-command local operations:

- `up` / `down`
- `eval`
- `smoke`
