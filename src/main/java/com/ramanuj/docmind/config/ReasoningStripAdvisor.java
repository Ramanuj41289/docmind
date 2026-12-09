package com.ramanuj.docmind.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;

/**
 * Strips model-specific reasoning parts and {@code reasoning_content} metadata
 * from replayed {@link AssistantMessage} history before sending requests to
 * OpenAI-compatible endpoints (such as Groq) that reject {@code reasoning_content}
 * on input assistant messages.
 */
public class ReasoningStripAdvisor implements BaseAdvisor {

	@Override
	public int getOrder() {
		return Ordered.LOWEST_PRECEDENCE - 10;
	}

	@Override
	public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
		Prompt prompt = request.prompt();
		List<Message> original = prompt.getInstructions();
		boolean modified = false;
		List<Message> cleaned = new java.util.ArrayList<>(original.size());
		for (Message msg : original) {
			if (msg instanceof AssistantMessage am && hasReasoning(am)) {
				modified = true;
				Map<String, Object> props = new LinkedHashMap<>(am.getMetadata());
				props.remove("reasoningContent");
				props.remove("reasoning_content");
				props.remove("reasoning");
				cleaned.add(AssistantMessage.builder()
						.content(am.getText() != null ? am.getText() : "")
						.properties(props)
						.toolCalls(am.getToolCalls())
						.media(am.getMedia())
						.build());
			} else {
				cleaned.add(msg);
			}
		}
		if (!modified) {
			return request;
		}
		return request.mutate().prompt(prompt.mutate().messages(cleaned).build()).build();
	}

	@Override
	public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
		return response;
	}

	private boolean hasReasoning(AssistantMessage am) {
		if (am.getReasoning() != null && !am.getReasoning().isEmpty()) {
			return true;
		}
		Map<String, Object> meta = am.getMetadata();
		return meta.containsKey("reasoningContent") || meta.containsKey("reasoning_content")
				|| meta.containsKey("reasoning");
	}
}
