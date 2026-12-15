package com.ramanuj.docmind.service;

import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
/**
 * Micrometer-backed {@link RagMetricsRecorder} exposing Prometheus/Grafana
 * metrics.
 */
@Service
public class MicrometerRagMetricsRecorder implements RagMetricsRecorder {
	private final MeterRegistry meterRegistry;

	@Override
	public void recordRagRequest(String mode, String modelTier, long durationMs, int retrievedChunks) {
		Timer.builder("docmind.rag.latency").tag("mode", mode).tag("tier", modelTier).register(meterRegistry)
				.record(durationMs, TimeUnit.MILLISECONDS);
		Counter.builder("docmind.rag.requests").tag("mode", mode).tag("tier", modelTier).register(meterRegistry)
				.increment();
		meterRegistry.summary("docmind.rag.retrieved.chunks", "mode", mode).record(retrievedChunks);
	}

	@Override
	public void recordCacheLookup(boolean hit) {
		Counter.builder("docmind.rag.cache.lookups").tag("result", hit ? "hit" : "miss").register(meterRegistry)
				.increment();
	}

	@Override
	public void recordTokenCount(String direction, int tokens) {
		if (tokens > 0)
			Counter.builder("docmind.rag.tokens").tag("direction", direction).register(meterRegistry).increment(tokens);
	}


	public MicrometerRagMetricsRecorder(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}
}