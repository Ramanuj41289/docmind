package com.ramanuj.docmind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.dto.CitationDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.ConversationDto;
import com.ramanuj.docmind.dto.ShareConversationResponseDto;
import com.ramanuj.docmind.dto.SharedChatViewDto;
import com.ramanuj.docmind.entity.ChatMessage;
import com.ramanuj.docmind.entity.Conversation;
import com.ramanuj.docmind.entity.DocumentMetadata;
import com.ramanuj.docmind.entity.MessageType;
import com.ramanuj.docmind.entity.SharedConversation;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.repository.ChatMessageRepository;
import com.ramanuj.docmind.repository.ConversationRepository;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
import com.ramanuj.docmind.repository.SharedConversationRepository;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ConversationContextAndSharingTest {

	@Mock
	private ConversationRepository conversationRepository;

	@Mock
	private ChatMessageRepository chatMessageRepository;

	@Mock
	private SessionService sessionService;

	@Mock
	private SharedConversationRepository sharedConversationRepository;

	@Mock
	private DocumentMetadataRepository documentMetadataRepository;

	@Mock
	private ChatClient chatClient;

	private AppProperties appProperties;
	private CitationCodec citationCodec;
	private ConversationService conversationService;
	private ConversationCompactionService compactionService;
	private ConversationSharingService sharingService;
	private ConversationHistoryWriter historyWriter;

	private User user;
	private Conversation conversation;

	@BeforeEach
	void setUp() {
		appProperties = new AppProperties();
		appProperties.getChat().setCompactKeepRecentMessages(2);
		citationCodec = new CitationCodec(JsonMapper.builder().build());

		sharingService = new ConversationSharingService(
				conversationRepository,
				sharedConversationRepository,
				chatMessageRepository,
				citationCodec);

		compactionService = new ConversationCompactionService(
				conversationRepository,
				chatMessageRepository,
				appProperties,
				chatClient);

		conversationService = new ConversationService(
				conversationRepository,
				chatMessageRepository,
				sessionService,
				documentMetadataRepository,
				sharingService,
				citationCodec);

		historyWriter = new ConversationHistoryWriter(
				chatMessageRepository,
				conversationRepository,
				citationCodec);

		user = User.builder().id(1L).username("ramanuj").email("ramanuj@example.com").password("encoded").build();
		conversation = Conversation.builder()
				.id("conv-1")
				.user(user)
				.title("Test Conversation")
				.createdAt(Instant.now().minus(java.time.Duration.ofHours(1)))
				.updatedAt(Instant.now())
				.build();
	}

	@Test
	void saveAssistantMessage_shouldSerializeCitationsAndDeserializeOnRead() {
		CitationDto citation = CitationDto.builder()
				.documentId(UUID.randomUUID())
				.fileName("policy.pdf")
				.pageNumber(3)
				.snippet("Sample excerpt")
				.similarityScore(0.91)
				.build();

		when(conversationRepository.findById("conv-1")).thenReturn(Optional.of(conversation));

		historyWriter.saveAssistantMessage("conv-1", "Answer with citation", List.of(citation));

		ArgumentCaptor<ChatMessage> msgCaptor = ArgumentCaptor.forClass(ChatMessage.class);
		verify(chatMessageRepository).save(msgCaptor.capture());
		String json = msgCaptor.getValue().getCitationsJson();
		assertNotNull(json);
		assertTrue(json.contains("policy.pdf"));

		ChatMessage savedMsg = ChatMessage.builder()
				.id(10L)
				.conversation(conversation)
				.messageType(MessageType.ASSISTANT)
				.content("Answer with citation")
				.citationsJson(json)
				.createdAt(Instant.now())
				.build();

		when(conversationRepository.findByIdAndUser("conv-1", user)).thenReturn(Optional.of(conversation));
		when(chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc("conv-1")).thenReturn(List.of(savedMsg));

		var result = conversationService.getConversationMessages("conv-1", user);
		assertEquals(1, result.size());
		assertEquals(1, result.get(0).citations().size());
		assertEquals("policy.pdf", result.get(0).citations().get(0).getFileName());
		assertEquals(3, result.get(0).citations().get(0).getPageNumber());
	}

	@Test
	void updateConversationContext_shouldPersistDocumentScopeAndRejectUnowned() {
		UUID docId = UUID.randomUUID();
		DocumentMetadata metadata = DocumentMetadata.builder().id(docId).user(user).build();
		when(conversationRepository.findByIdAndUser("conv-1", user)).thenReturn(Optional.of(conversation));
		when(documentMetadataRepository.findByIdAndUser(docId, user)).thenReturn(Optional.of(metadata));

		ConversationDto updated = conversationService.updateConversationContext("conv-1", docId, user);
		assertEquals(docId, updated.activeDocumentId());
		verify(conversationRepository).save(conversation);

		ConversationDto cleared = conversationService.updateConversationContext("conv-1", null, user);
		assertNull(cleared.activeDocumentId());

		UUID otherDocId = UUID.randomUUID();
		when(documentMetadataRepository.findByIdAndUser(otherDocId, user)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class,
				() -> conversationService.updateConversationContext("conv-1", otherDocId, user));
	}

	@Test
	void compactConversation_shouldSummarizeOlderMessagesWhenExceedingKeepCount() {
		List<ChatMessage> messages = new ArrayList<>();
		for (long i = 1; i <= 4; i++) {
			messages.add(ChatMessage.builder()
					.id(i)
					.conversation(conversation)
					.messageType(i % 2 == 1 ? MessageType.USER : MessageType.ASSISTANT)
					.content("Message " + i)
					.createdAt(Instant.now().plus(java.time.Duration.ofMinutes(i)))
					.build());
		}

		ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class, RETURNS_SELF);
		ChatClient.CallResponseSpec callResponseSpec = mock(ChatClient.CallResponseSpec.class);
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(anyString())).thenReturn(requestSpec);
		when(requestSpec.user(anyString())).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callResponseSpec);
		when(callResponseSpec.content()).thenReturn("Compacted summary of messages 1 and 2.");

		when(conversationRepository.findByIdAndUser("conv-1", user)).thenReturn(Optional.of(conversation));
		when(chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc("conv-1")).thenReturn(messages);

		CompactConversationResponseDto response = compactionService.compactConversation("conv-1", user);
		assertEquals("conv-1", response.conversationId());
		assertEquals("Compacted summary of messages 1 and 2.", response.summary());
		assertEquals(2L, response.compactedUpToMessageId());
		assertEquals(2, response.summarizedMessageCount());
		assertEquals(2L, conversation.getCompactedUpToMessageId());
	}

	@Test
	void shareRevokeAndReadSharedConversation_shouldManageLifecycle() {
		when(conversationRepository.findByIdAndUser("conv-1", user)).thenReturn(Optional.of(conversation));
		when(sharedConversationRepository.findByConversation_IdAndActiveTrue("conv-1")).thenReturn(Optional.empty());
		when(sharedConversationRepository.save(any(SharedConversation.class)))
				.thenAnswer(inv -> inv.getArgument(0));

		ShareConversationResponseDto share = sharingService.shareConversation("conv-1", user);
		assertTrue(share.active());
		assertNotNull(share.shareToken());
		assertEquals("/?share=" + share.shareToken(), share.sharePath());

		SharedConversation sharedEntity = SharedConversation.builder()
				.shareToken(share.shareToken())
				.conversation(conversation)
				.createdByUserId(1L)
				.active(true)
				.createdAt(Instant.now())
				.build();
		when(sharedConversationRepository.findByShareTokenAndActiveTrue(share.shareToken()))
				.thenReturn(Optional.of(sharedEntity));
		when(chatMessageRepository.findByConversation_IdOrderByCreatedAtAsc("conv-1")).thenReturn(List.of());

		SharedChatViewDto view = sharingService.getSharedConversation(share.shareToken());
		assertEquals("Test Conversation", view.title());
		assertEquals(share.shareToken(), view.shareToken());

		when(sharedConversationRepository.findByConversation_IdAndActiveTrue("conv-1"))
				.thenReturn(Optional.of(sharedEntity));
		sharingService.revokeShare("conv-1", user);
		assertEquals(false, sharedEntity.isActive());

		when(sharedConversationRepository.findByShareTokenAndActiveTrue("revoked-token"))
				.thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class,
				() -> sharingService.getSharedConversation("revoked-token"));
	}
}
