package com.ramanuj.docmind.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ramanuj.docmind.service.DocumentAuditAgent;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;

/**
 * Configures LangChain4j {@link ChatModel} and declarative {@link AiServices}
 * beans using the active Spring AI OpenAI-compatible provider settings.
 */
@Configuration
public class LangChain4jConfig {

	@Bean
	public ChatModel langChain4jChatModel(
			@Value("${spring.ai.openai.chat.api-key:${spring.ai.openai.api-key:test-api-key}}") String apiKey,
			@Value("${spring.ai.openai.chat.base-url:${spring.ai.openai.base-url:https://api.openai.com/v1}}") String baseUrl,
			@Value("${spring.ai.openai.chat.options.model:${spring.ai.openai.chat.model:gpt-4o-mini}}") String modelName) {
		return OpenAiChatModel.builder().apiKey(apiKey).baseUrl(baseUrl).modelName(modelName).temperature(0.2).build();
	}

	@Bean
	public DocumentAuditAgent documentAuditAgent(ChatModel langChain4jChatModel) {
		return AiServices.builder(DocumentAuditAgent.class).chatModel(langChain4jChatModel).build();
	}
}