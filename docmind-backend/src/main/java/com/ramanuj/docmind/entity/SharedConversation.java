package com.ramanuj.docmind.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
@Entity
@Table(name = "shared_conversations")
public class SharedConversation {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "share_token", nullable = false, unique = true, length = 64)
	private String shareToken;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private Conversation conversation;

	@Column(name = "created_by_user_id", nullable = false)
	private Long createdByUserId;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "expires_at")
	private Instant expiresAt;


	public SharedConversation() {}

	public SharedConversation(UUID id, String shareToken, Conversation conversation, Long createdByUserId, boolean active, Instant createdAt, Instant expiresAt) {
		this.id = id;
		this.shareToken = shareToken;
		this.conversation = conversation;
		this.createdByUserId = createdByUserId;
		this.active = active;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
	}

	public UUID getId() {
		return id;
	}

	public String getShareToken() {
		return shareToken;
	}

	public Conversation getConversation() {
		return conversation;
	}

	public Long getCreatedByUserId() {
		return createdByUserId;
	}

	public boolean isActive() {
		return active;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public void setShareToken(String shareToken) {
		this.shareToken = shareToken;
	}

	public void setConversation(Conversation conversation) {
		this.conversation = conversation;
	}

	public void setCreatedByUserId(Long createdByUserId) {
		this.createdByUserId = createdByUserId;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}

	public static SharedConversationBuilder builder() {
		return new SharedConversationBuilder();
	}

	public static class SharedConversationBuilder {
		private UUID id;
		private String shareToken;
		private Conversation conversation;
		private Long createdByUserId;
		private boolean active = true;
		private Instant createdAt;
		private Instant expiresAt;
		public SharedConversationBuilder id(UUID id) {
			this.id = id;
			return this;
		}
		public SharedConversationBuilder shareToken(String shareToken) {
			this.shareToken = shareToken;
			return this;
		}
		public SharedConversationBuilder conversation(Conversation conversation) {
			this.conversation = conversation;
			return this;
		}
		public SharedConversationBuilder createdByUserId(Long createdByUserId) {
			this.createdByUserId = createdByUserId;
			return this;
		}
		public SharedConversationBuilder active(boolean active) {
			this.active = active;
			return this;
		}
		public SharedConversationBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public SharedConversationBuilder expiresAt(Instant expiresAt) {
			this.expiresAt = expiresAt;
			return this;
		}
		public SharedConversation build() {
			return new SharedConversation(this.id, this.shareToken, this.conversation, this.createdByUserId, this.active, this.createdAt, this.expiresAt);
		}
	}
}