package com.ramanuj.docmind.controller;

import java.time.Instant;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ramanuj.docmind.dto.ApiResponse;
import com.ramanuj.docmind.dto.SharedChatViewDto;
import com.ramanuj.docmind.service.ConversationSharingService;

import io.swagger.v3.oas.annotations.Operation;
@RestController
@RequestMapping("/api/v1/shared")
public class SharedChatController {

	private final ConversationSharingService conversationSharingService;

	@Operation(summary = "Get shared conversation", description = "Public read-only endpoint for viewing a shared conversation by token.")
	@GetMapping("/{shareToken}")
	public ResponseEntity<ApiResponse<SharedChatViewDto>> getSharedConversation(@PathVariable String shareToken) {
		SharedChatViewDto view = conversationSharingService.getSharedConversation(shareToken);
		return ResponseEntity.ok(ApiResponse.<SharedChatViewDto>builder().success(true).message("Shared conversation retrieved successfully")
				.data(view).timestamp(Instant.now()).build());
	}


	public SharedChatController(ConversationSharingService conversationSharingService) {
		this.conversationSharingService = conversationSharingService;
	}
}