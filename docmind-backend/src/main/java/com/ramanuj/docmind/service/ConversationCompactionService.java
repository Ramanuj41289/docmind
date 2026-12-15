package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.entity.ChatMessage;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;
/**
 * Summarizes older conversation turns into a persisted compacted summary while
 * preserving recent messages.
 */
@Service
public class ConversationCompactionService {

	private static final int DEFAULT_KEEP_RECENT_MESSAGES = 10;

	private final ConversationRepository conversationRepository;
	private final ChatMessageRepository chatMessageRepository;
	private final AppProperties appProperties;
	private final ChatClient chatClient;

	@Transactional
	public CompactConversationResponseDto compactConversation(String conversationId, User user) {
		if (user == null || user.getId() == null) {
			throw new IllegalArgumentException("Authenticated user is required");
		}
		if (conversationId == null || conversationId.isBlank()) {
			throw new IllegalArgumentException("Conversation ID is required");
		}
		Conversation conversation = conversationRepository.findByIdAndUser(conversationId, user)
				.orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));

		List<ChatMessage> messages = chatMessageRepository
				.findByConversation_IdOrderByCreatedAtAsc(conversation.getId());
		int keepRecent = appProperties != null && appProperties.getChat() != null
				? Math.max(1, appProperties.getChat().getCompactKeepRecentMessages())
				: DEFAULT_KEEP_RECENT_MESSAGES;
		if (messages.size() <= keepRecent) {
			return new CompactConversationResponseDto(conversation.getId(),
					conversation.getCompactedSummary() != null ? conversation.getCompactedSummary() : "",
					conversation.getCompactedUpToMessageId(), 0);
		}

		List<ChatMessage> olderMessages = messages.subList(0, messages.size() - keepRecent);
		Long alreadyCompactedUpTo = conversation.getCompactedUpToMessageId();
		List<ChatMessage> toSummarize = olderMessages.stream()
				.filter(m -> alreadyCompactedUpTo == null || (m.getId() != null && m.getId() > alreadyCompactedUpTo))
				.toList();

		if (toSummarize.isEmpty()) {
			return new CompactConversationResponseDto(conversation.getId(),
					conversation.getCompactedSummary() != null ? conversation.getCompactedSummary() : "",
					conversation.getCompactedUpToMessageId(), 0);
		}

		StringBuilder transcript = new StringBuilder();
		if (conversation.getCompactedSummary() != null && !conversation.getCompactedSummary().isBlank()) {
			transcript.append("Existing summary:\n").append(conversation.getCompactedSummary())
					.append("\n\nNew messages to merge:\n");
		}
		for (ChatMessage msg : toSummarize) {
			transcript.append(msg.getMessageType()).append(": ").append(msg.getContent()).append("\n");
		}

		String summary = chatClient.prompt().system(
				"Summarize this conversation concisely, preserving key facts, decisions, document references, and user goals.")
				.user(transcript.toString()).call().content();

		Long lastCompactedId = toSummarize.get(toSummarize.size() - 1).getId();
		conversation.setCompactedSummary(summary);
		conversation.setCompactedUpToMessageId(lastCompactedId);
		conversation.setUpdatedAt(Instant.now());
		conversationRepository.save(conversation);
		return new CompactConversationResponseDto(conversation.getId(), summary, lastCompactedId, toSummarize.size());
	}


	public ConversationCompactionService(ConversationRepository conversationRepository, ChatMessageRepository chatMessageRepository, AppProperties appProperties, ChatClient chatClient) {
		this.conversationRepository = conversationRepository;
		this.chatMessageRepository = chatMessageRepository;
		this.appProperties = appProperties;
		this.chatClient = chatClient;
	}
}
