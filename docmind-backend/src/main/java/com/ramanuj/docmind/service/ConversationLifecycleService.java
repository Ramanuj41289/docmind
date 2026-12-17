package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ConversationRepository;
/**
 * Manages conversation creation, ownership checks, and active document scope updates
 * during RAG chat turns.
 */
@Service
public class ConversationLifecycleService {

	private final ConversationRepository conversationRepository;

	public String resolveConversationId(String requestedId) {
		if (requestedId == null || requestedId.isBlank()) {
			return UUID.randomUUID().toString();
		}
		return requestedId;
	}

	public Conversation ensureConversationExists(String conversationId, User user, String question,
			UUID requestedDocumentId) {
		var existing = conversationRepository.findByIdAndUser(conversationId, user);
		if (existing.isPresent()) {
			Conversation conversation = existing.get();
			if (requestedDocumentId != null && !requestedDocumentId.equals(conversation.getActiveDocumentId())) {
				conversation.setActiveDocumentId(requestedDocumentId);
				conversationRepository.save(conversation);
			}
			return conversation;
		}
		if (conversationRepository.existsById(conversationId)) {
			throw new ResourceNotFoundException("Conversation not found");
		}
		String title = question.length() > 50 ? question.substring(0, 47) + "..." : question;
		Instant now = Instant.now();
		Conversation conversation = Conversation.builder().id(conversationId).title(title).user(user)
				.activeDocumentId(requestedDocumentId).createdAt(now).updatedAt(now).build();
		Conversation saved = conversationRepository.save(conversation);
		return saved != null ? saved : conversation;
	}

	public String resolveCompactedSummary(Conversation conversation) {
		if (conversation == null || conversation.getCompactedSummary() == null
				|| conversation.getCompactedSummary().isBlank()) {
			return "None.";
		}
		return conversation.getCompactedSummary();
	}


	public ConversationLifecycleService(ConversationRepository conversationRepository) {
		this.conversationRepository = conversationRepository;
	}
}
