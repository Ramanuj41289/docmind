# Golden RAG Eval Dataset

`golden-rag-dataset.json` defines regression cases used by `RagEvalGateTest`.

## Schema

Each case contains:

- `id`: unique test case ID
- `question`: query sent to `/api/v1/chat/query`
- `documentId`: optional UUID scope
- `topK`: retrieval depth override
- `requiredPhrases`: weak relevance signals
- `forbiddenPhrases`: weak hallucination signals
- `minRelevance`, `minFaithfulness`, `maxHallucination`: per-case thresholds

## Running locally

Set endpoint/token and run only eval gate:

```bash
EVAL_BASE_URL=http://localhost:8081
EVAL_BEARER_TOKEN=replace_me
./mvnw -Dtest=RagEvalGateTest test
```

Optional LLM-as-judge mode:

```bash
EVAL_JUDGE_ENABLED=true
EVAL_JUDGE_BASE_URL=https://api.openai.com/v1
EVAL_JUDGE_MODEL=gpt-4o-mini
EVAL_JUDGE_API_KEY=replace_me
./mvnw -Dtest=RagEvalGateTest test
```
