
package com.ramanuj.docmind.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
@Schema(name = "ChatRequest", description = "Request for conversational RAG. Controls question answering and retrieval, not document indexing.")
public class ChatRequestDto {

	@NotBlank(message = "Question cannot be empty")
	@Schema(description = "Natural-language question to answer using the user's indexed documents.", example = "What are the key risks described in the report?", requiredMode = Schema.RequiredMode.REQUIRED)
	private String question;

	@Schema(description = "Optional document identifier to restrict retrieval to one document.", example = "8b9f1b72-5b8f-4c4c-9d4d-7d0c8c0e1234")
	private UUID documentId;

	@Min(1)
	@Max(50)
	@Schema(description = "Maximum number of relevant chunks retrieved for this question. Retrieval parameter only.", minimum = "1", maximum = "50", example = "5")
	private Integer topK;

	@DecimalMin("0.0")
	@DecimalMax("1.0")
	@Schema(description = "Minimum similarity threshold for vector retrieval. Retrieval parameter only.", minimum = "0.0", maximum = "1.0", example = "0.70")
	private Double minSimilarity;

	@Schema(description = "Existing conversation identifier. If omitted, a new conversation is created.", example = "conv-7f42d1")
	private String conversationId;


	public ChatRequestDto() {}

	public ChatRequestDto(String question, UUID documentId, Integer topK, Double minSimilarity, String conversationId) {
		this.question = question;
		this.documentId = documentId;
		this.topK = topK;
		this.minSimilarity = minSimilarity;
		this.conversationId = conversationId;
	}

	public String getQuestion() {
		return question;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public Integer getTopK() {
		return topK;
	}

	public Double getMinSimilarity() {
		return minSimilarity;
	}

	public String getConversationId() {
		return conversationId;
	}

	public void setQuestion(String question) {
		this.question = question;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setTopK(Integer topK) {
		this.topK = topK;
	}

	public void setMinSimilarity(Double minSimilarity) {
		this.minSimilarity = minSimilarity;
	}

	public void setConversationId(String conversationId) {
		this.conversationId = conversationId;
	}

	public static ChatRequestDtoBuilder builder() {
		return new ChatRequestDtoBuilder();
	}

	public static class ChatRequestDtoBuilder {
		private String question;
		private UUID documentId;
		private Integer topK;
		private Double minSimilarity;
		private String conversationId;
		public ChatRequestDtoBuilder question(String question) {
			this.question = question;
			return this;
		}
		public ChatRequestDtoBuilder documentId(UUID documentId) {
			this.documentId = documentId;
			return this;
		}
		public ChatRequestDtoBuilder topK(Integer topK) {
			this.topK = topK;
			return this;
		}
		public ChatRequestDtoBuilder minSimilarity(Double minSimilarity) {
			this.minSimilarity = minSimilarity;
			return this;
		}
		public ChatRequestDtoBuilder conversationId(String conversationId) {
			this.conversationId = conversationId;
			return this;
		}
		public ChatRequestDto build() {
			return new ChatRequestDto(this.question, this.documentId, this.topK, this.minSimilarity, this.conversationId);
		}
	}
}
