
package com.ramanuj.docmind.dto;

import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(
    name = "ChatResponse",
    description = "Generated answer, conversation reference, response timing, and source citations."
)
public class ChatResponseDto {

    @Schema(
        description = "Generated answer based on the retrieved document context.",
        example = "The report identifies three principal risks..."
    )
    private String answer;

    @Schema(
        description = "Conversation identifier used to persist and retrieve chat history.",
        example = "conv-7f42d1"
    )
    private String conversationId;

    @Schema(
        description = "Source chunks used to ground the generated answer."
    )
    private List<CitationDto> citations;

    @Schema(
        description = "End-to-end response time in milliseconds.",
        example = "842"
    )
    private Long responseTimeMs;

    @Schema(
        description = "Optional runtime evaluation metadata for quality and observability signals."
    )
    private Map<String, Object> evalMetadata;


	public ChatResponseDto() {}

	public ChatResponseDto(String answer, String conversationId, List<CitationDto> citations, Long responseTimeMs, Map<String, Object> evalMetadata) {
		this.answer = answer;
		this.conversationId = conversationId;
		this.citations = citations;
		this.responseTimeMs = responseTimeMs;
		this.evalMetadata = evalMetadata;
	}

	public String getAnswer() {
		return answer;
	}

	public String getConversationId() {
		return conversationId;
	}

	public List<CitationDto> getCitations() {
		return citations;
	}

	public Long getResponseTimeMs() {
		return responseTimeMs;
	}

	public Map<String, Object> getEvalMetadata() {
		return evalMetadata;
	}

	public void setAnswer(String answer) {
		this.answer = answer;
	}

	public void setConversationId(String conversationId) {
		this.conversationId = conversationId;
	}

	public void setCitations(List<CitationDto> citations) {
		this.citations = citations;
	}

	public void setResponseTimeMs(Long responseTimeMs) {
		this.responseTimeMs = responseTimeMs;
	}

	public void setEvalMetadata(Map<String, Object> evalMetadata) {
		this.evalMetadata = evalMetadata;
	}

	public static ChatResponseDtoBuilder builder() {
		return new ChatResponseDtoBuilder();
	}

	public static class ChatResponseDtoBuilder {
		private String answer;
		private String conversationId;
		private List<CitationDto> citations;
		private Long responseTimeMs;
		private Map<String, Object> evalMetadata;
		public ChatResponseDtoBuilder answer(String answer) {
			this.answer = answer;
			return this;
		}
		public ChatResponseDtoBuilder conversationId(String conversationId) {
			this.conversationId = conversationId;
			return this;
		}
		public ChatResponseDtoBuilder citations(List<CitationDto> citations) {
			this.citations = citations;
			return this;
		}
		public ChatResponseDtoBuilder responseTimeMs(Long responseTimeMs) {
			this.responseTimeMs = responseTimeMs;
			return this;
		}
		public ChatResponseDtoBuilder evalMetadata(Map<String, Object> evalMetadata) {
			this.evalMetadata = evalMetadata;
			return this;
		}
		public ChatResponseDto build() {
			return new ChatResponseDto(this.answer, this.conversationId, this.citations, this.responseTimeMs, this.evalMetadata);
		}
	}
}
