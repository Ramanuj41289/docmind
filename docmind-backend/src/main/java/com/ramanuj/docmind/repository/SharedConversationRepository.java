package com.ramanuj.docmind.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ramanuj.docmind.entity.SharedConversation;

public interface SharedConversationRepository extends JpaRepository<SharedConversation, UUID> {
	Optional<SharedConversation> findByShareTokenAndActiveTrue(String shareToken);
	Optional<SharedConversation> findByConversation_IdAndActiveTrue(String conversationId);
	void deleteByConversation_Id(String conversationId);
}