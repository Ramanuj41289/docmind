package com.ramanuj.docmind.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.dto.ChatMessageDto;
import com.ramanuj.docmind.dto.CitationDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.ConversationDto;
import com.ramanuj.docmind.dto.ShareConversationResponseDto;
import com.ramanuj.docmind.dto.SharedChatViewDto;
import com.ramanuj.docmind.entity.ChatMessage;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.SharedConversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
import com.ramanuj.docmind.repository.SharedConversationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ConversationService {
	private static final int DEFAULT_KEEP_RECENT_MESSAGES = 10;
	private final ConversationRepository conversationRepository;
	private final ChatMessageRepository chatMessageRepository;
	private final SessionService sessionService;
	private final SharedConversationRepository sharedConversationRepository;
	private final DocumentMetadataRepository documentMetadataRepository;
	private final AppProperties appProperties;
	private final ChatClient chatClient;
	private final ObjectMapper objectMapper;

	public List<ConversationDto> getUserConversations(User user) {
		validateUser(user);
		return conversationRepository.findByUserOrderByUpdatedAtDesc(user).stream().map(this::toConversationDto)
				.toList();
	}

	public List<ChatMessageDto> getConversationMessages(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		return chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc(conversation.getId()).stream()
				.map(this::toChatMessageDto).toList();
	}

	@Transactional
	public ConversationDto updateConversationContext(String conversationId, UUID documentId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		if (documentId != null)
			documentMetadataRepository.findByIdAndUser(documentId, user)
					.orElseThrow(() -> new ResourceNotFoundException("Document not found"));
		conversation.setActiveDocumentId(documentId);
		conversation.setUpdatedAt(LocalDateTime.now());
		conversationRepository.save(conversation);
		return toConversationDto(conversation);
	}

	@Transactional
	public CompactConversationResponseDto compactConversation(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		List<ChatMessage> messages = chatMessageRepository
				.findByConversation_IdOrderByCreatedAtAsc(conversation.getId());
		int keepRecent = appProperties != null && appProperties.getChat() != null
				? Math.max(1, appProperties.getChat().getCompactKeepRecentMessages())
				: DEFAULT_KEEP_RECENT_MESSAGES;
		if (messages.size() <= keepRecent)
			return new CompactConversationResponseDto(conversation.getId(),
					conversation.getCompactedSummary() != null ? conversation.getCompactedSummary() : "",
					conversation.getCompactedUpToMessageId(), 0);
		List<ChatMessage> olderMessages = messages.subList(0, messages.size() - keepRecent);
		Long alreadyCompactedUpTo = conversation.getCompactedUpToMessageId();
		List<ChatMessage> toSummarize = olderMessages.stream()
				.filter(m -> alreadyCompactedUpTo == null || (m.getId() != null && m.getId() > alreadyCompactedUpTo))
				.toList();

		if (toSummarize.isEmpty())
			return new CompactConversationResponseDto(conversation.getId(),
					conversation.getCompactedSummary() != null ? conversation.getCompactedSummary() : "",
					conversation.getCompactedUpToMessageId(), 0);
		StringBuilder transcript = new StringBuilder();
		if (conversation.getCompactedSummary() != null && !conversation.getCompactedSummary().isBlank())
			transcript.append("Existing summary:\n").append(conversation.getCompactedSummary())
					.append("\n\nNew messages to merge:\n");
		for (ChatMessage msg : toSummarize)
			transcript.append(msg.getMessageType()).append(": ").append(msg.getContent()).append("\n");
		String summary = chatClient.prompt().system(
				"Summarize this conversation concisely, preserving key facts, decisions, document references, and user goals.")
				.user(transcript.toString()).call().content();
		Long lastCompactedId = toSummarize.get(toSummarize.size() - 1).getId();
		conversation.setCompactedSummary(summary);
		conversation.setCompactedUpToMessageId(lastCompactedId);
		conversation.setUpdatedAt(LocalDateTime.now());
		conversationRepository.save(conversation);
		return new CompactConversationResponseDto(conversation.getId(), summary, lastCompactedId, toSummarize.size());
	}

	@Transactional
	public ShareConversationResponseDto shareConversation(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		SharedConversation existing = sharedConversationRepository
				.findByConversation_IdAndActiveTrue(conversation.getId()).orElse(null);
		if (existing != null
				&& (existing.getExpiresAt() == null || existing.getExpiresAt().isAfter(LocalDateTime.now())))
			return toShareResponse(existing);
		String token = UUID.randomUUID().toString().replace("-", "");
		SharedConversation created = SharedConversation.builder().shareToken(token).conversation(conversation)
				.createdByUserId(user.getId()).active(true).createdAt(LocalDateTime.now()).build();
		SharedConversation saved = sharedConversationRepository.save(created);
		return toShareResponse(saved != null ? saved : created);
	}

	@Transactional
	public void revokeShare(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		sharedConversationRepository.findByConversation_IdAndActiveTrue(conversation.getId()).ifPresent(shared -> {
			shared.setActive(false);
			sharedConversationRepository.save(shared);
		});
	}

	public SharedChatViewDto getSharedConversation(String shareToken) {
		if (shareToken == null || shareToken.isBlank())
			throw new IllegalArgumentException("Share token is required");
		SharedConversation shared = sharedConversationRepository.findByShareTokenAndActiveTrue(shareToken)
				.orElseThrow(() -> new ResourceNotFoundException("Shared conversation not found"));
		if (shared.getExpiresAt() != null && shared.getExpiresAt().isBefore(LocalDateTime.now()))
			throw new ResourceNotFoundException("Shared conversation has expired");
		Conversation conversation = shared.getConversation();
		List<ChatMessageDto> messages = chatMessageRepository
				.findByConversation_IdOrderByCreatedAtAsc(conversation.getId()).stream().map(this::toChatMessageDto)
				.toList();
		return new SharedChatViewDto(shared.getShareToken(), conversation.getTitle(),
				conversation.getActiveDocumentId(), conversation.getCompactedSummary(), shared.getCreatedAt(),
				messages);
	}

	@Transactional
	public void deleteConversation(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		if (sharedConversationRepository != null)
			sharedConversationRepository.deleteByConversation_Id(conversation.getId());

		// Delete the JPA conversation and its messages first. CascadeType.ALL and
		// orphanRemoval handle message deletion.
		conversationRepository.delete(conversation);

		// Delete Session Memory only after the JPA transaction commits.
		registerSessionCleanup(conversationId);
	}

	private void registerSessionCleanup(String conversationId) {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

				@Override
				public void afterCommit() {
					cleanupSession(conversationId);
				}
			});
		} else
			cleanupSession(conversationId);
	}

	private void cleanupSession(String conversationId) {
		try {
			var session = sessionService.findById(conversationId);
			if (session != null)
				sessionService.delete(conversationId);
		} catch (Exception ex) {
			log.error("Failed to delete Session Memory after conversation deletion: conversationId={}", conversationId,
					ex);
		}
	}

	private Conversation findOwnedConversation(String conversationId, User user) {
		return conversationRepository.findByIdAndUser(conversationId, user)
				.orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
	}

	private ConversationDto toConversationDto(Conversation conversation) {
		return new ConversationDto(conversation.getId(), conversation.getTitle(), conversation.getCreatedAt(),
				conversation.getUpdatedAt(), conversation.getActiveDocumentId(), conversation.getCompactedSummary(),
				conversation.getCompactedUpToMessageId());
	}

	private ChatMessageDto toChatMessageDto(ChatMessage message) {
		return new ChatMessageDto(message.getId(), message.getMessageType(), message.getContent(),
				message.getCreatedAt(), deserializeCitations(message.getCitationsJson()));
	}

	private List<CitationDto> deserializeCitations(String citationsJson) {
		if (citationsJson == null || citationsJson.isBlank() || objectMapper == null) {
			return List.of();
		}
		try {
			return objectMapper.readValue(citationsJson, new TypeReference<List<CitationDto>>() {
			});
		} catch (Exception ex) {
			log.warn("Failed to deserialize citations", ex);
			return List.of();
		}
	}

	private ShareConversationResponseDto toShareResponse(SharedConversation shared) {
		return new ShareConversationResponseDto(shared.getShareToken(), "/?share=" + shared.getShareToken(),
				shared.getCreatedAt(), shared.getExpiresAt(), shared.isActive());
	}

	private void validateConversationId(String conversationId) {
		if (conversationId == null || conversationId.isBlank()) {
			throw new IllegalArgumentException("Conversation ID is required");
		}
	}

	private void validateUser(User user) {
		if (user == null || user.getId() == null) {
			throw new IllegalArgumentException("Authenticated user is required");
		}
	}
}