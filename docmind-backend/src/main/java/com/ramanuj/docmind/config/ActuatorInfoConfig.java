package com.ramanuj.docmind.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publishes AI release metadata for prompt/model version traceability.
 */
@Configuration
public class ActuatorInfoConfig {

	@Bean
	public InfoContributor aiVersionInfoContributor(
			@Value("${app.ai.prompt-version:rag-system-v1}") String promptVersion,
			@Value("${app.ai.model-version:openai:gpt-4o-mini}") String modelVersion) {
		return builder -> builder.withDetail("ai", java.util.Map.of("promptVersion", promptVersion, "modelVersion", modelVersion));
	}
}
