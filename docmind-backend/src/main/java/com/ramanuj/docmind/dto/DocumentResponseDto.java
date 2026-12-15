
package com.ramanuj.docmind.dto;

import java.util.UUID;

import com.ramanuj.docmind.entity.DocumentStatus;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(name = "DocumentIndexingResponse", description = "Result of document upload and indexing. Includes the created document ID and chunk count.")
public class DocumentResponseDto {

	@Schema(description = "Identifier assigned to the uploaded document.")
	private UUID id;

	@Schema(description = "Original uploaded filename.", example = "annual-report.pdf")
	private String fileName;

	@Schema(description = "Uploaded file size in bytes.", example = "245760")
	private Long fileSize;

	@Schema(description = "Document indexing lifecycle status. Typical values include PROCESSING, INDEXED and FAILED.", example = "INDEXED")
	private DocumentStatus status;

	@Schema(description = "Number of text chunks created and submitted to the vector store.")
	private Integer chunksCreated;

	@Schema(description = "Human-readable ingestion result.", example = "File indexed successfully")
	private String message;


	public DocumentResponseDto() {}

	public DocumentResponseDto(UUID id, String fileName, Long fileSize, DocumentStatus status, Integer chunksCreated, String message) {
		this.id = id;
		this.fileName = fileName;
		this.fileSize = fileSize;
		this.status = status;
		this.chunksCreated = chunksCreated;
		this.message = message;
	}

	public UUID getId() {
		return id;
	}

	public String getFileName() {
		return fileName;
	}

	public Long getFileSize() {
		return fileSize;
	}

	public DocumentStatus getStatus() {
		return status;
	}

	public Integer getChunksCreated() {
		return chunksCreated;
	}

	public String getMessage() {
		return message;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public void setFileSize(Long fileSize) {
		this.fileSize = fileSize;
	}

	public void setStatus(DocumentStatus status) {
		this.status = status;
	}

	public void setChunksCreated(Integer chunksCreated) {
		this.chunksCreated = chunksCreated;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public static DocumentResponseDtoBuilder builder() {
		return new DocumentResponseDtoBuilder();
	}

	public static class DocumentResponseDtoBuilder {
		private UUID id;
		private String fileName;
		private Long fileSize;
		private DocumentStatus status;
		private Integer chunksCreated;
		private String message;
		public DocumentResponseDtoBuilder id(UUID id) {
			this.id = id;
			return this;
		}
		public DocumentResponseDtoBuilder fileName(String fileName) {
			this.fileName = fileName;
			return this;
		}
		public DocumentResponseDtoBuilder fileSize(Long fileSize) {
			this.fileSize = fileSize;
			return this;
		}
		public DocumentResponseDtoBuilder status(DocumentStatus status) {
			this.status = status;
			return this;
		}
		public DocumentResponseDtoBuilder chunksCreated(Integer chunksCreated) {
			this.chunksCreated = chunksCreated;
			return this;
		}
		public DocumentResponseDtoBuilder message(String message) {
			this.message = message;
			return this;
		}
		public DocumentResponseDto build() {
			return new DocumentResponseDto(this.id, this.fileName, this.fileSize, this.status, this.chunksCreated, this.message);
		}
	}
}
