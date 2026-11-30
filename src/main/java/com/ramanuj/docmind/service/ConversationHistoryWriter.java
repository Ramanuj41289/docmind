package com.ramanuj.docmind.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ramanuj.docmind.dto.CitationDto;
import com.ramanuj.docmind.entity.ChatMessage;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.MessageType;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConversationHistoryWriter {

	private final ChatMessageRepository chatMessageRepository;
	private final ConversationRepository conversationRepository;
	private final ObjectMapper objectMapper;

	@Transactional
	public void saveUserMessage(String conversationId, String content) {
		saveMessage(conversationId, MessageType.USER, content, null);
	}

	@Transactional
	public void saveAssistantMessage(String conversationId, String content) {
		saveAssistantMessage(conversationId, content, List.of());
	}

	@Transactional
	public void saveAssistantMessage(String conversationId, String content, List<CitationDto> citations) {
		String citationsJson = serializeCitations(citations);
		saveMessage(conversationId, MessageType.ASSISTANT, content, citationsJson);
	}

	private String serializeCitations(List<CitationDto> citations) {
		if (citations == null || citations.isEmpty() || objectMapper == null) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(citations);
		} catch (Exception ex) {
			log.warn("Failed to serialize citations", ex);
			return null;
		}
	}

	private void saveMessage(String conversationId, MessageType messageType, String content, String citationsJson) {
		if (conversationId == null || conversationId.isBlank()) {
			throw new IllegalArgumentException("Conversation ID is required");
		}
		if (content == null || content.isBlank()) {
			return;
		}
		Conversation conversation = conversationRepository.findById(conversationId)
				.orElseThrow(() -> new IllegalStateException("Conversation not found: " + conversationId));
		LocalDateTime now = LocalDateTime.now();
		ChatMessage message = ChatMessage.builder().conversation(conversation).messageType(messageType).content(content)
				.citationsJson(citationsJson).createdAt(now).build();
		chatMessageRepository.save(message);

		// The conversation is managed by the current JPA transaction. Hibernate
		// automatically persists this change.
		conversation.setUpdatedAt(now);
	}
}