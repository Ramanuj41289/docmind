
package com.ramanuj.docmind.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
@Schema(name = "SimilaritySearchRequest", description = "Request for standalone vector similarity retrieval over indexed document chunks.")
public class SearchRequestDto {

	@NotBlank(message = "Query cannot be empty")
	@Schema(description = "Text query used to find semantically similar indexed document chunks.", example = "Explain the fund's liquidity risk.", requiredMode = Schema.RequiredMode.REQUIRED)
	private String query;

	@Schema(description = "Optional document identifier. If omitted, searches all indexed documents owned by the authenticated user.", example = "8b9f1b72-5b8f-4c4c-9d4d-7d0c8c0e1234")
	private UUID documentId;

	@Schema(description = "Maximum number of similar chunks returned by retrieval. This parameter does not control document indexing or chunk creation.", minimum = "1", maximum = "50", example = "10")
	private Integer topK;

	@Schema(description = "Minimum similarity threshold for retrieval. Null or non-positive values use the configured default.", minimum = "0.0", maximum = "1.0", example = "0.70")
	private Double similaritySearch;


	public SearchRequestDto() {}

	public SearchRequestDto(String query, UUID documentId, Integer topK, Double similaritySearch) {
		this.query = query;
		this.documentId = documentId;
		this.topK = topK;
		this.similaritySearch = similaritySearch;
	}

	public String getQuery() {
		return query;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public Integer getTopK() {
		return topK;
	}

	public Double getSimilaritySearch() {
		return similaritySearch;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setTopK(Integer topK) {
		this.topK = topK;
	}

	public void setSimilaritySearch(Double similaritySearch) {
		this.similaritySearch = similaritySearch;
	}

	public static SearchRequestDtoBuilder builder() {
		return new SearchRequestDtoBuilder();
	}

	public static class SearchRequestDtoBuilder {
		private String query;
		private UUID documentId;
		private Integer topK;
		private Double similaritySearch;
		public SearchRequestDtoBuilder query(String query) {
			this.query = query;
			return this;
		}
		public SearchRequestDtoBuilder documentId(UUID documentId) {
			this.documentId = documentId;
			return this;
		}
		public SearchRequestDtoBuilder topK(Integer topK) {
			this.topK = topK;
			return this;
		}
		public SearchRequestDtoBuilder similaritySearch(Double similaritySearch) {
			this.similaritySearch = similaritySearch;
			return this;
		}
		public SearchRequestDto build() {
			return new SearchRequestDto(this.query, this.documentId, this.topK, this.similaritySearch);
		}
	}
}
