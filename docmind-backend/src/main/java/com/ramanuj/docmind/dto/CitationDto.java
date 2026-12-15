
package com.ramanuj.docmind.dto;

import java.util.Map;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(name = "Citation", description = "A retrieved source chunk and its document, page, similarity, and metadata details.")
public class CitationDto {

	@Schema(description = "Identifier of the source document.")
	private UUID documentId;

	@Schema(description = "Original uploaded filename.", example = "annual-report.pdf")
	private String fileName;

	@Schema(description = "Zero-based index of the indexed text chunk.", example = "3")
	private Integer chunkIndex;

	@Schema(description = "Source page number when supplied by the document parser.", example = "12")
	private Integer pageNumber;

	@Schema(description = "Retrieved text excerpt used as evidence.")
	private String snippet;

	@Schema(description = "Similarity score derived from the vector-store distance metadata, when available.", example = "0.87")
	private Double similarityScore;

	@Schema(description = "Additional source metadata stored with the indexed vector chunk.")
	private Map<String, Object> metaData;


	public CitationDto() {}

	public CitationDto(UUID documentId, String fileName, Integer chunkIndex, Integer pageNumber, String snippet, Double similarityScore, Map<String, Object> metaData) {
		this.documentId = documentId;
		this.fileName = fileName;
		this.chunkIndex = chunkIndex;
		this.pageNumber = pageNumber;
		this.snippet = snippet;
		this.similarityScore = similarityScore;
		this.metaData = metaData;
	}

	public UUID getDocumentId() {
		return documentId;
	}

	public String getFileName() {
		return fileName;
	}

	public Integer getChunkIndex() {
		return chunkIndex;
	}

	public Integer getPageNumber() {
		return pageNumber;
	}

	public String getSnippet() {
		return snippet;
	}

	public Double getSimilarityScore() {
		return similarityScore;
	}

	public Map<String, Object> getMetaData() {
		return metaData;
	}

	public void setDocumentId(UUID documentId) {
		this.documentId = documentId;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public void setChunkIndex(Integer chunkIndex) {
		this.chunkIndex = chunkIndex;
	}

	public void setPageNumber(Integer pageNumber) {
		this.pageNumber = pageNumber;
	}

	public void setSnippet(String snippet) {
		this.snippet = snippet;
	}

	public void setSimilarityScore(Double similarityScore) {
		this.similarityScore = similarityScore;
	}

	public void setMetaData(Map<String, Object> metaData) {
		this.metaData = metaData;
	}

	public static CitationDtoBuilder builder() {
		return new CitationDtoBuilder();
	}

	public static class CitationDtoBuilder {
		private UUID documentId;
		private String fileName;
		private Integer chunkIndex;
		private Integer pageNumber;
		private String snippet;
		private Double similarityScore;
		private Map<String, Object> metaData;
		public CitationDtoBuilder documentId(UUID documentId) {
			this.documentId = documentId;
			return this;
		}
		public CitationDtoBuilder fileName(String fileName) {
			this.fileName = fileName;
			return this;
		}
		public CitationDtoBuilder chunkIndex(Integer chunkIndex) {
			this.chunkIndex = chunkIndex;
			return this;
		}
		public CitationDtoBuilder pageNumber(Integer pageNumber) {
			this.pageNumber = pageNumber;
			return this;
		}
		public CitationDtoBuilder snippet(String snippet) {
			this.snippet = snippet;
			return this;
		}
		public CitationDtoBuilder similarityScore(Double similarityScore) {
			this.similarityScore = similarityScore;
			return this;
		}
		public CitationDtoBuilder metaData(Map<String, Object> metaData) {
			this.metaData = metaData;
			return this;
		}
		public CitationDto build() {
			return new CitationDto(this.documentId, this.fileName, this.chunkIndex, this.pageNumber, this.snippet, this.similarityScore, this.metaData);
		}
	}
}
