package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.ai.session.SessionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ramanuj.docmind.dto.ChatMessageDto;
import com.ramanuj.docmind.dto.ConversationDto;
import com.ramanuj.docmind.entity.ChatMessage;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
@Service
@Transactional(readOnly = true)
public class ConversationService {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ConversationService.class);

	private final ConversationRepository conversationRepository;
	private final ChatMessageRepository chatMessageRepository;
	private final SessionService sessionService;
	private final DocumentMetadataRepository documentMetadataRepository;
	private final ConversationSharingService conversationSharingService;
	private final CitationCodec citationCodec;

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
		if (documentId != null) {
			documentMetadataRepository.findByIdAndUser(documentId, user)
					.orElseThrow(() -> new ResourceNotFoundException("Document not found"));
		}
		conversation.setActiveDocumentId(documentId);
		conversation.setUpdatedAt(Instant.now());
		conversationRepository.save(conversation);
		return toConversationDto(conversation);
	}

	@Transactional
	public void deleteConversation(String conversationId, User user) {
		validateUser(user);
		validateConversationId(conversationId);
		Conversation conversation = findOwnedConversation(conversationId, user);
		if (conversationSharingService != null) {
			conversationSharingService.deleteSharesForConversation(conversation.getId());
		}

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
		} else {
			cleanupSession(conversationId);
		}
	}

	private void cleanupSession(String conversationId) {
		try {
			var session = sessionService.findById(conversationId);
			if (session != null) {
				sessionService.delete(conversationId);
			}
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
				message.getCreatedAt(), citationCodec != null ? citationCodec.deserialize(message.getCitationsJson()) : List.of());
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


	public ConversationService(ConversationRepository conversationRepository, ChatMessageRepository chatMessageRepository, SessionService sessionService, DocumentMetadataRepository documentMetadataRepository, ConversationSharingService conversationSharingService, CitationCodec citationCodec) {
		this.conversationRepository = conversationRepository;
		this.chatMessageRepository = chatMessageRepository;
		this.sessionService = sessionService;
		this.documentMetadataRepository = documentMetadataRepository;
		this.conversationSharingService = conversationSharingService;
		this.citationCodec = citationCodec;
	}
}
