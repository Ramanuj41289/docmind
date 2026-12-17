
package com.ramanuj.docmind.dto;

import java.time.Instant;
import java.util.UUID;

import com.ramanuj.docmind.entity.ChunkStrategy;
import com.ramanuj.docmind.entity.DocumentStatus;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(name = "DocumentMetadata", description = "Document metadata and indexing lifecycle information. Does not expose retrieval settings.")
public class DocumentMetadataDto {

	@Schema(description = "Document identifier.")
	private UUID id;

	@Schema(description = "Original uploaded filename.", example = "annual-report.pdf")
	private String filename;

	@Schema(description = "Detected or supplied MIME content type.", example = "application/pdf")
	private String contentType;

	@Schema(description = "File size in bytes.", example = "245760")
	private Long fileSize;

	@Schema(description = "Number of parsed document units/pages.", example = "18")
	private Integer totalPages;

	@Schema(description = "Number of chunks indexed in the vector store.", example = "42")
	private Integer totalChunks;

	@Schema(description = "Chunking strategy used at indexing time: STANDARD (short documents) or LONG (smaller chunks with overlap). Null for documents indexed before adaptive chunking.", example = "STANDARD")
	private ChunkStrategy chunkStrategy;
	
	@Schema(description = "Document indexing status.", example = "INDEXED")
	private DocumentStatus status;

	@Schema(description = "Processing error message when indexing fails; otherwise null.")
	private String errorMessage;

	@Schema(description = "Document record creation timestamp.", example = "2026-11-25T14:30:00")
	private Instant createdAt;

	@Schema(description = "Most recent document record update timestamp.", example = "2026-11-25T14:32:00")
	private Instant updatedAt;


	public DocumentMetadataDto() {}

	public DocumentMetadataDto(UUID id, String filename, String contentType, Long fileSize, Integer totalPages, Integer totalChunks, DocumentStatus status, String errorMessage, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.filename = filename;
		this.contentType = contentType;
		this.fileSize = fileSize;
		this.totalPages = totalPages;
		this.totalChunks = totalChunks;
		this.status = status;
		this.errorMessage = errorMessage;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public String getFilename() {
		return filename;
	}

	public String getContentType() {
		return contentType;
	}

	public Long getFileSize() {
		return fileSize;
	}

	public Integer getTotalPages() {
		return totalPages;
	}

	public Integer getTotalChunks() {
		return totalChunks;
	}

	public DocumentStatus getStatus() {
		return status;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public void setFilename(String filename) {
		this.filename = filename;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public void setFileSize(Long fileSize) {
		this.fileSize = fileSize;
	}

	public void setTotalPages(Integer totalPages) {
		this.totalPages = totalPages;
	}

	public void setTotalChunks(Integer totalChunks) {
		this.totalChunks = totalChunks;
	}

	public void setStatus(DocumentStatus status) {
		this.status = status;
	}

	public void setErrorMessage(String errorMessage) {
		this.errorMessage = errorMessage;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
	
	public ChunkStrategy getChunkStrategy() {
		return chunkStrategy;
	}

	public void setChunkStrategy(ChunkStrategy chunkStrategy) {
		this.chunkStrategy = chunkStrategy;
	}

	public static DocumentMetadataDtoBuilder builder() {
		return new DocumentMetadataDtoBuilder();
	}

	public static class DocumentMetadataDtoBuilder {
		private UUID id;
		private String filename;
		private String contentType;
		private Long fileSize;
		private Integer totalPages;
		private Integer totalChunks;
		private DocumentStatus status;
		private String errorMessage;
		private Instant createdAt;
		private Instant updatedAt;
		public DocumentMetadataDtoBuilder id(UUID id) {
			this.id = id;
			return this;
		}
		public DocumentMetadataDtoBuilder filename(String filename) {
			this.filename = filename;
			return this;
		}
		public DocumentMetadataDtoBuilder contentType(String contentType) {
			this.contentType = contentType;
			return this;
		}
		public DocumentMetadataDtoBuilder fileSize(Long fileSize) {
			this.fileSize = fileSize;
			return this;
		}
		public DocumentMetadataDtoBuilder totalPages(Integer totalPages) {
			this.totalPages = totalPages;
			return this;
		}
		public DocumentMetadataDtoBuilder totalChunks(Integer totalChunks) {
			this.totalChunks = totalChunks;
			return this;
		}
		public DocumentMetadataDtoBuilder status(DocumentStatus status) {
			this.status = status;
			return this;
		}
		public DocumentMetadataDtoBuilder errorMessage(String errorMessage) {
			this.errorMessage = errorMessage;
			return this;
		}
		public DocumentMetadataDtoBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public DocumentMetadataDtoBuilder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}
		public DocumentMetadataDto build() {
			return new DocumentMetadataDto(this.id, this.filename, this.contentType, this.fileSize, this.totalPages, this.totalChunks, this.status, this.errorMessage, this.createdAt, this.updatedAt);
		}
	}
}
