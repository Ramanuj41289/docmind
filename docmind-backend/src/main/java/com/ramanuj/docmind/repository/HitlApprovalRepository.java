package com.ramanuj.docmind.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ramanuj.docmind.entity.HitlApprovalRequest;

/**
 * Repository for querying and updating LangGraph4j HITL approval records.
 */
public interface HitlApprovalRepository extends JpaRepository<HitlApprovalRequest, Long> {
	Optional<HitlApprovalRequest> findByThreadIdAndUserId(String threadId, Long userId);

	List<HitlApprovalRequest> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, String status);
}