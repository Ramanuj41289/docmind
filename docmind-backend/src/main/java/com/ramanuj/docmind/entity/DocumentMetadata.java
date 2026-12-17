package com.ramanuj.docmind.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
@Entity
@Table(name="document_metadata")
public class DocumentMetadata {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	
	@Column(nullable = false)
	private String filename;
	
	@Column(nullable = false)
	private String contentType;
	private Long fileSize;
	private Integer totalPages;
	private Integer totalChunks;
	
	// Chunking strategy used at indexing time; null for documents indexed before adaptive chunking
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private ChunkStrategy chunkStrategy;
	
	@Enumerated(EnumType.STRING)
	
	private DocumentStatus status;
	
	@Column(length = 1000)
	private String errorMessage;
	
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
	private Instant updatedAt;
	
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;


	public DocumentMetadata() {}

	public DocumentMetadata(UUID id, String filename, String contentType, Long fileSize, Integer totalPages, Integer totalChunks, DocumentStatus status, String errorMessage, Instant createdAt, Instant updatedAt, User user) {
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
		this.user = user;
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

	public User getUser() {
		return user;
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

	public void setUser(User user) {
		this.user = user;
	}
	
	public ChunkStrategy getChunkStrategy() {
		return chunkStrategy;
	}

	public void setChunkStrategy(ChunkStrategy chunkStrategy) {
		this.chunkStrategy = chunkStrategy;
	}

	public static DocumentMetadataBuilder builder() {
		return new DocumentMetadataBuilder();
	}

	public static class DocumentMetadataBuilder {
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
		private User user;
		public DocumentMetadataBuilder id(UUID id) {
			this.id = id;
			return this;
		}
		public DocumentMetadataBuilder filename(String filename) {
			this.filename = filename;
			return this;
		}
		public DocumentMetadataBuilder contentType(String contentType) {
			this.contentType = contentType;
			return this;
		}
		public DocumentMetadataBuilder fileSize(Long fileSize) {
			this.fileSize = fileSize;
			return this;
		}
		public DocumentMetadataBuilder totalPages(Integer totalPages) {
			this.totalPages = totalPages;
			return this;
		}
		public DocumentMetadataBuilder totalChunks(Integer totalChunks) {
			this.totalChunks = totalChunks;
			return this;
		}
		public DocumentMetadataBuilder status(DocumentStatus status) {
			this.status = status;
			return this;
		}
		public DocumentMetadataBuilder errorMessage(String errorMessage) {
			this.errorMessage = errorMessage;
			return this;
		}
		public DocumentMetadataBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public DocumentMetadataBuilder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}
		public DocumentMetadataBuilder user(User user) {
			this.user = user;
			return this;
		}
		public DocumentMetadata build() {
			return new DocumentMetadata(this.id, this.filename, this.contentType, this.fileSize, this.totalPages, this.totalChunks, this.status, this.errorMessage, this.createdAt, this.updatedAt, this.user);
		}
	}

}
