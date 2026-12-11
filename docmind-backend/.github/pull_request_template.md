## What changed

- 

## Why

- 

## AI Eval Gate checklist

- [ ] Golden dataset updates reviewed (`src/test/resources/evals/golden-rag-dataset.json`)
- [ ] Eval gate run locally or in CI (`RagEvalGateTest`)
- [ ] Relevance/Faithfulness thresholds unchanged or justified
- [ ] Hallucination threshold unchanged or justified
- [ ] Eval report artifact attached or linked (CI `rag-eval-report.json`)

## Prompt/Model versioning

- [ ] `app.ai.prompt-version` updated if prompt behavior changed
- [ ] `app.ai.model-version` updated if model/provider changed
- [ ] Release notes include prompt/model versions

## Deployment and rollback readiness

- [ ] `docker compose -f infra/docker-compose.yml up -d --build` validated (if infra impacted)
- [ ] Rollback plan documented for this change
- [ ] No destructive DB change without rollback/mitigation

## Observability and operations

- [ ] Health endpoint verified (`/actuator/health`)
- [ ] Prometheus scrape path unaffected (`/actuator/prometheus`)
- [ ] Request correlation preserved (`X-Request-Id`)
- [ ] Alerts or dashboards updated (if relevant)

## Security and guardrails

- [ ] Authz/authn behavior reviewed
- [ ] Guardrail behavior reviewed (prompt-injection/PII)
- [ ] MCP/A2A tool exposure reviewed (if relevant)

## Test evidence

```text
Paste key command outputs here.
```
