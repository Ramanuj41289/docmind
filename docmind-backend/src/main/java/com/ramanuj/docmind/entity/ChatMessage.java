																																																																																																																package com.ramanuj.docmind.entity;

import java.time.Instant;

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
@Table(name = "chat_messages")
public class ChatMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "conversation_id", nullable = false)
	private Conversation conversation;

	@Enumerated(EnumType.STRING)
	@Column(name = "message_type", nullable = false)
	private MessageType messageType;

	@Column(columnDefinition = "TEXT", nullable = false)
	private String content;
	
	@Column(name = "citations_json", columnDefinition = "TEXT")
	private String citationsJson;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;



	public ChatMessage() {}

	public ChatMessage(Long id, Conversation conversation, MessageType messageType, String content, String citationsJson, Instant createdAt) {
		this.id = id;
		this.conversation = conversation;
		this.messageType = messageType;
		this.content = content;
		this.citationsJson = citationsJson;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Conversation getConversation() {
		return conversation;
	}

	public MessageType getMessageType() {
		return messageType;
	}

	public String getContent() {
		return content;
	}

	public String getCitationsJson() {
		return citationsJson;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setConversation(Conversation conversation) {
		this.conversation = conversation;
	}

	public void setMessageType(MessageType messageType) {
		this.messageType = messageType;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public void setCitationsJson(String citationsJson) {
		this.citationsJson = citationsJson;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public static ChatMessageBuilder builder() {
		return new ChatMessageBuilder();
	}

	public static class ChatMessageBuilder {
		private Long id;
		private Conversation conversation;
		private MessageType messageType;
		private String content;
		private String citationsJson;
		private Instant createdAt;
		public ChatMessageBuilder id(Long id) {
			this.id = id;
			return this;
		}
		public ChatMessageBuilder conversation(Conversation conversation) {
			this.conversation = conversation;
			return this;
		}
		public ChatMessageBuilder messageType(MessageType messageType) {
			this.messageType = messageType;
			return this;
		}
		public ChatMessageBuilder content(String content) {
			this.content = content;
			return this;
		}
		public ChatMessageBuilder citationsJson(String citationsJson) {
			this.citationsJson = citationsJson;
			return this;
		}
		public ChatMessageBuilder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}
		public ChatMessage build() {
			return new ChatMessage(this.id, this.conversation, this.messageType, this.content, this.citationsJson, this.createdAt);
		}
	}
}