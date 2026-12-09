package com.ramanuj.docmind.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ramanuj.docmind.dto.ChatMessageDto;
import com.ramanuj.docmind.dto.SharedChatViewDto;
import com.ramanuj.docmind.entity.MessageType;
import com.ramanuj.docmind.exception.GlobalExceptionHandler;
import com.ramanuj.docmind.exception.ResourceNotFoundException;
import com.ramanuj.docmind.service.ConversationSharingService;

@ExtendWith(MockitoExtension.class)
class SharedChatControllerTest {

	@Mock
	private ConversationSharingService conversationSharingService;

	@InjectMocks
	private SharedChatController sharedChatController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(sharedChatController)
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void getSharedConversation_shouldReturnSharedView() throws Exception {
		SharedChatViewDto view = new SharedChatViewDto(
				"tok123",
				"Shared Q&A",
				null,
				"Summary",
				LocalDateTime.now(),
				List.of(new ChatMessageDto(1L, MessageType.USER, "Hello?", LocalDateTime.now())));

		when(conversationSharingService.getSharedConversation("tok123")).thenReturn(view);

		mockMvc.perform(get("/api/v1/shared/tok123"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.shareToken").value("tok123"))
				.andExpect(jsonPath("$.data.title").value("Shared Q&A"))
				.andExpect(jsonPath("$.data.messages[0].content").value("Hello?"));
	}

	@Test
	void getSharedConversation_shouldReturnNotFoundWhenMissing() throws Exception {
		when(conversationSharingService.getSharedConversation("missing"))
				.thenThrow(new ResourceNotFoundException("Shared conversation not found"));

		mockMvc.perform(get("/api/v1/shared/missing"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false));
	}
}
