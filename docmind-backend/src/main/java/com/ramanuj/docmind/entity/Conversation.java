package com.ramanuj.docmind.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
@Entity
@Table(name = "conversations")
public class Conversation {
    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;


    @Column(nullable = false)
    private String title;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChatMessage> messages = new ArrayList<>();
    
    @Column(name = "active_document_id")
    private UUID activeDocumentId;

    @Column(name = "compacted_summary", columnDefinition = "TEXT")
    private String compactedSummary;

    @Column(name = "compacted_up_to_message_id")
    private Long compactedUpToMessageId;


	public Conversation() {}

	public Conversation(String id, User user, String title, Instant createdAt, Instant updatedAt, List<ChatMessage> messages, UUID activeDocumentId, String compactedSummary, Long compactedUpToMessageId) {
		this.id = id;
		this.user = user;
		this.title = title;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.messages = messages;
		this.activeDocumentId = activeDocumentId;
		this.compactedSummary = compactedSummary;
		this.compactedUpToMessageId = compactedUpToMessageId;
	}

	public String getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getTitle() {
		return title;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public List<ChatMessage> getMessages() {
		return messages;
	}

	public UUID getActiveDocumentId() {
		return activeDocumentId;
	}

	public String getCompactedSummary() {
		return compactedSummary;
	}

	public Long getCompactedUpToMessageId() {
		return compactedUpToMessageId;
	}

	public void setId(String id) {
		this.id = id;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public void setMessages(List<ChatMessage> messages) {
		this.messages = messages;
	}

	public void setActiveDocumentId(UUID activeDocumentId) {
		this.activeDocumentId = activeDocumentId;
	}

	public void setCompactedSummary(String compactedSummary) {
		this.compactedSummary = compactedSummary;
	}

	public void setCompactedUpToMessageId(Long compactedUpToMessageId) {
		this.compactedUpToMessageId = compactedUpToMessageId;
	}

	public static ConversationBuilder builder() {
		return new ConversationBuilder();
	}

	public static class ConversationBuilder {
		private String id;
		private User user;
		private String title;
		private Instant createdAt;
		private Instant updatedAt;
		private List<ChatMessage> messages = new ArrayList<>();
		private UUID activeDocumentId;
		private String compactedSummary;
		private Long compactedUpToMessageId;
		public ConversationBuilder id(String id) {
			this.id = id;
			return this;
		}
		public ConversationBuilder user(User user) {
			this.user = user;
			return this;
		}
		public ConversationBuilder title(String title) {
			this.title = title;
			return this;
		}
		public ConversationBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public ConversationBuilder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}
		public ConversationBuilder messages(List<ChatMessage> messages) {
			this.messages = messages;
			return this;
		}
		public ConversationBuilder activeDocumentId(UUID activeDocumentId) {
			this.activeDocumentId = activeDocumentId;
			return this;
		}
		public ConversationBuilder compactedSummary(String compactedSummary) {
			this.compactedSummary = compactedSummary;
			return this;
		}
		public ConversationBuilder compactedUpToMessageId(Long compactedUpToMessageId) {
			this.compactedUpToMessageId = compactedUpToMessageId;
			return this;
		}
		public Conversation build() {
			return new Conversation(this.id, this.user, this.title, this.createdAt, this.updatedAt, this.messages, this.activeDocumentId, this.compactedSummary, this.compactedUpToMessageId);
		}
	}
}
