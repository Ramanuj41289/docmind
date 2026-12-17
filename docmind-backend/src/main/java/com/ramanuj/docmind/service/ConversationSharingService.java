package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ramanuj.docmind.dto.ChatMessageDto;
import com.ramanuj.docmind.dto.ShareConversationResponseDto;
import com.ramanuj.docmind.dto.SharedChatViewDto;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.SharedConversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;
import com.ramanuj.docmind.repository.SharedConversationRepository;
/**
 * Manages public share links and read-only shared conversation views.
 */
@Service
@Transactional(readOnly = true)
public class ConversationSharingService {

	private final ConversationRepository conversationRepository;
	private final SharedConversationRepository sharedConversationRepository;
	private final ChatMessageRepository chatMessageRepository;
	private final CitationCodec citationCodec;

	@Transactional
	public ShareConversationResponseDto shareConversation(String conversationId, User user) {
		validateUserAndConversationId(conversationId, user);
		Conversation conversation = conversationRepository.findByIdAndUser(conversationId, user)
				.orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
		SharedConversation existing = sharedConversationRepository
				.findByConversation_IdAndActiveTrue(conversation.getId()).orElse(null);
		if (existing != null
				&& (existing.getExpiresAt() == null || existing.getExpiresAt().isAfter(Instant.now()))) {
			return toShareResponse(existing);
		}
		String token = UUID.randomUUID().toString().replace("-", "");
		SharedConversation created = SharedConversation.builder().shareToken(token).conversation(conversation)
				.createdByUserId(user.getId()).active(true).createdAt(Instant.now()).build();
		SharedConversation saved = sharedConversationRepository.save(created);
		return toShareResponse(saved != null ? saved : created);
	}

	@Transactional
	public void revokeShare(String conversationId, User user) {
		validateUserAndConversationId(conversationId, user);
		Conversation conversation = conversationRepository.findByIdAndUser(conversationId, user)
				.orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
		sharedConversationRepository.findByConversation_IdAndActiveTrue(conversation.getId()).ifPresent(shared -> {
			shared.setActive(false);
			sharedConversationRepository.save(shared);
		});
	}

	public SharedChatViewDto getSharedConversation(String shareToken) {
		if (shareToken == null || shareToken.isBlank()) {
			throw new IllegalArgumentException("Share token is required");
		}
		SharedConversation shared = sharedConversationRepository.findByShareTokenAndActiveTrue(shareToken)
				.orElseThrow(() -> new ResourceNotFoundException("Shared conversation not found"));
		if (shared.getExpiresAt() != null && shared.getExpiresAt().isBefore(Instant.now())) {
			throw new ResourceNotFoundException("Shared conversation has expired");
		}
		Conversation conversation = shared.getConversation();
		List<ChatMessageDto> messages = chatMessageRepository
				.findByConversation_IdOrderByCreatedAtAsc(conversation.getId()).stream()
				.map(m -> new ChatMessageDto(m.getId(), m.getMessageType(), m.getContent(), m.getCreatedAt(),
						citationCodec.deserialize(m.getCitationsJson())))
				.toList();
		return new SharedChatViewDto(shared.getShareToken(), conversation.getTitle(),
				conversation.getActiveDocumentId(), conversation.getCompactedSummary(), shared.getCreatedAt(),
				messages);
	}

	@Transactional
	public void deleteSharesForConversation(String conversationId) {
		if (sharedConversationRepository != null) {
			sharedConversationRepository.deleteByConversation_Id(conversationId);
		}
	}

	private ShareConversationResponseDto toShareResponse(SharedConversation shared) {
		return new ShareConversationResponseDto(shared.getShareToken(), "/?share=" + shared.getShareToken(),
				shared.getCreatedAt(), shared.getExpiresAt(), shared.isActive());
	}

	private void validateUserAndConversationId(String conversationId, User user) {
		if (user == null || user.getId() == null) {
			throw new IllegalArgumentException("Authenticated user is required");
		}
		if (conversationId == null || conversationId.isBlank()) {
			throw new IllegalArgumentException("Conversation ID is required");
		}
	}


	public ConversationSharingService(ConversationRepository conversationRepository, SharedConversationRepository sharedConversationRepository, ChatMessageRepository chatMessageRepository, CitationCodec citationCodec) {
		this.conversationRepository = conversationRepository;
		this.sharedConversationRepository = sharedConversationRepository;
		this.chatMessageRepository = chatMessageRepository;
		this.citationCodec = citationCodec;
	}
}
