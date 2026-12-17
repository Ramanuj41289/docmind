package com.ramanuj.docmind.controller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ramanuj.docmind.config.SecurityUtils;
import com.ramanuj.docmind.dto.ApiErrorResponse;
import com.ramanuj.docmind.dto.ChatMessageDto;
import com.ramanuj.docmind.dto.ChatRequestDto;
import com.ramanuj.docmind.dto.ChatResponseDto;
import com.ramanuj.docmind.dto.CompactConversationResponseDto;
import com.ramanuj.docmind.dto.ConversationContextRequestDto;
import com.ramanuj.docmind.dto.ConversationDto;
import com.ramanuj.docmind.dto.SearchRequestDto;
import com.ramanuj.docmind.dto.SearchResultDto;
import com.ramanuj.docmind.dto.ShareConversationResponseDto;
import com.ramanuj.docmind.dto.StructuredAnswerDto;
import com.ramanuj.docmind.service.ConversationCompactionService;
import com.ramanuj.docmind.service.ConversationService;
import com.ramanuj.docmind.service.ConversationSharingService;
import com.ramanuj.docmind.service.RagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import reactor.core.publisher.Flux;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

	private final RagService ragService;
	private final ConversationService conversationService;
	private final ConversationCompactionService conversationCompactionService;
	private final ConversationSharingService conversationSharingService;

	// Added structured logging for key operations
	private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(ChatController.class);

	@Operation(summary = "Ask a question", description = "Submits a question to the document assistant and returns an answer with source citations.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Question answered successfully"),
			@ApiResponse(responseCode = "400", description = "Invalid request or validation failure", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "404", description = "Referenced document or conversation not found", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Document or conversation not found\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@PostMapping("/query")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<ChatResponseDto>> askQuestion(
			@Valid @RequestBody ChatRequestDto request, Authentication authentication) {
		logger.info("Received askQuestion request for userId={}, conversationId={}",
				SecurityUtils.requireUser(authentication).getId(), request.getConversationId());
		ChatResponseDto result = ragService.askQuestion(request, SecurityUtils.requireUser(authentication));
		logger.info("askQuestion completed for userId={}, conversationId={}", SecurityUtils.requireUser(authentication).getId(),
				request.getConversationId());
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<ChatResponseDto>builder().success(true)
				.data(result).timestamp(Instant.now()).build());
	}
	
	@Operation(summary = "Ask a structured question", description = "Returns a typed JSON answer with confidence score, key points, and source files.")
	@PostMapping("/structured")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<StructuredAnswerDto>> askStructuredQuestion(
			@Valid @RequestBody ChatRequestDto request, Authentication authentication) {
		StructuredAnswerDto result = ragService.askStructuredQuestion(request, SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<StructuredAnswerDto>builder()
				.success(true).data(result).timestamp(Instant.now()).build());
	}

	@Operation(summary = "Stream an answer", description = "Streams the document assistant's answer as server-sent events. The conversation ID is returned in the X-Conversation-Id response header.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Answer stream started successfully", content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE, schema = @Schema(type = "string"))),
			@ApiResponse(responseCode = "400", description = "Invalid request or validation failure", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "404", description = "Referenced document or conversation not found", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Document or conversation not found\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public ResponseEntity<Flux<String>> streamQuestion(@Valid @RequestBody ChatRequestDto request,
			Authentication authentication) {
		logger.info("Received streamQuestion request for userId={}, conversationId={}",
				SecurityUtils.requireUser(authentication).getId(), request.getConversationId());
		if (request.getConversationId() == null || request.getConversationId().isBlank())
			request.setConversationId(UUID.randomUUID().toString());
		Flux<String> stream = ragService.streamQuestionAnswer(request, SecurityUtils.requireUser(authentication));
		logger.info("streamQuestion initiated for userId={}, conversationId={}", SecurityUtils.requireUser(authentication).getId(),
				request.getConversationId());
		return ResponseEntity.ok().header("X-Conversation-Id", request.getConversationId())
				.contentType(MediaType.TEXT_EVENT_STREAM).body(stream);
	}

	@Operation(summary = "Search similar document chunks", description = "Performs vector similarity search over indexed document chunks belonging to the authenticated user.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Similarity search completed successfully"),
			@ApiResponse(responseCode = "400", description = "Invalid search request", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class))),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "404", description = "Referenced document not found", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Document not found\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@PostMapping("/search/similarity")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<SearchResultDto>> searchSimilar(
			@Valid @RequestBody SearchRequestDto request, Authentication authentication) {
		SearchResultDto result = ragService.searchSimilarChunks(request, SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<SearchResultDto>builder().success(true)
				.data(result).timestamp(Instant.now()).build());
	}

	@Operation(summary = "Get conversations", description = "Retrieves conversations belonging to the authenticated user.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Conversations retrieved successfully"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@GetMapping("/conversations")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<List<ConversationDto>>> getConversations(
			Authentication authentication) {
		List<ConversationDto> conversations = conversationService.getUserConversations(SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<List<ConversationDto>>builder().success(true)
				.message("Conversations retrieved successfully").data(conversations).timestamp(Instant.now())
				.build());
	}

	@Operation(summary = "Get conversation messages", description = "Retrieves messages for a conversation belonging to the authenticated user.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Conversation messages retrieved successfully"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "404", description = "Conversation not found", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Conversation not found\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@GetMapping("/conversations/{conversationId}/messages")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<List<ChatMessageDto>>> getConversationMessages(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			Authentication authentication) {
		List<ChatMessageDto> messages = conversationService.getConversationMessages(conversationId,
				SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<List<ChatMessageDto>>builder().success(true)
				.message("Conversation messages retrieved successfully").data(messages).timestamp(Instant.now())
				.build());
	}

	@Operation(summary = "Compact conversation", description = "Summarizes older messages while keeping the most recent messages intact.")
	@PostMapping("/conversations/{conversationId}/compact")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<CompactConversationResponseDto>> compactConversation(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			Authentication authentication) {
		CompactConversationResponseDto result = conversationCompactionService.compactConversation(conversationId,
				SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<CompactConversationResponseDto>builder()
				.success(true).message("Conversation compacted successfully").data(result)
				.timestamp(Instant.now()).build());
	}

	@Operation(summary = "Update conversation context", description = "Switches or clears the active document scope for a conversation.")
	@PatchMapping("/conversations/{conversationId}/context")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<ConversationDto>> updateConversationContext(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			@RequestBody(required = false) ConversationContextRequestDto request, Authentication authentication) {
		UUID documentId = request != null ? request.documentId() : null;
		ConversationDto updated = conversationService.updateConversationContext(conversationId, documentId,
				SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<ConversationDto>builder().success(true)
				.message("Conversation context updated successfully").data(updated).timestamp(Instant.now())
				.build());
	}

	@Operation(summary = "Share conversation", description = "Creates or returns an active read-only share link for a conversation.")
	@PostMapping("/conversations/{conversationId}/share")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<ShareConversationResponseDto>> shareConversation(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			Authentication authentication) {
		ShareConversationResponseDto share = conversationSharingService.shareConversation(conversationId,
				SecurityUtils.requireUser(authentication));
		return ResponseEntity
				.ok(com.ramanuj.docmind.dto.ApiResponse.<ShareConversationResponseDto>builder().success(true)
						.message("Share link created successfully").data(share).timestamp(Instant.now()).build());
	}

	@Operation(summary = "Revoke conversation share link", description = "Revokes the active read-only share link for a conversation.")
	@DeleteMapping("/conversations/{conversationId}/share")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<Void>> revokeShare(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			Authentication authentication) {
		conversationSharingService.revokeShare(conversationId, SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<Void>builder().success(true)
				.message("Share link revoked successfully").data(null).timestamp(Instant.now()).build());
	}

	@Operation(summary = "Delete conversation", description = "Deletes a conversation belonging to the authenticated user.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Conversation deleted successfully"),
			@ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Invalid username or password\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "403", description = "Access denied", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"You do not have permission to access this resource\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "404", description = "Conversation not found", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"Conversation not found\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))),
			@ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ApiErrorResponse.class), examples = @ExampleObject(value = "{\"success\":false,\"message\":\"An unexpected error occurred\",\"data\":null,\"timestamp\":\"2026-11-26T16:30:00\"}"))) })
	@DeleteMapping("/conversations/{conversationId}")
	public ResponseEntity<com.ramanuj.docmind.dto.ApiResponse<Void>> deleteConversation(
			@Parameter(description = "Conversation identifier", required = true) @PathVariable String conversationId,
			Authentication authentication) {
		conversationService.deleteConversation(conversationId, SecurityUtils.requireUser(authentication));
		return ResponseEntity.ok(com.ramanuj.docmind.dto.ApiResponse.<Void>builder().success(true)
				.message("Conversation deleted successfully").data(null).timestamp(Instant.now()).build());
	}


	public ChatController(RagService ragService, ConversationService conversationService, ConversationCompactionService conversationCompactionService, ConversationSharingService conversationSharingService) {
		this.ragService = ragService;
		this.conversationService = conversationService;
		this.conversationCompactionService = conversationCompactionService;
		this.conversationSharingService = conversationSharingService;
	}
}