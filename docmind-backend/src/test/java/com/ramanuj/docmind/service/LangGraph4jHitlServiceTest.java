package com.ramanuj.docmind.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ramanuj.docmind.dto.HitlDecisionRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowStatusDto;
import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.HitlApprovalRequest;
import com.ramanuj.docmind.entity.Role;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.repository.HitlApprovalRepository;

@ExtendWith(MockitoExtension.class)
class LangGraph4jHitlServiceTest {

	@Mock
	private DocumentAuditService documentAuditService;

	@Mock
	private HitlApprovalRepository hitlApprovalRepository;
	private LangGraph4jHitlService hitlService;

	@BeforeEach
	void setUp() throws Exception {
		hitlService = new LangGraph4jHitlService(documentAuditService, hitlApprovalRepository);
		hitlService.initGraph();
		when(hitlApprovalRepository.save(any(HitlApprovalRequest.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void startAndApproveWorkflow_shouldPauseAtHumanReviewThenComplete() {
		UUID docId = UUID.randomUUID();
		User user = User.builder().id(5L).username("ramanuj").role(Role.USER).build();
		when(documentAuditService.auditDocument(docId, "Check risks", user)).thenReturn(
				new StructuredAuditDto("Audit summary", "MEDIUM", List.of("Finding 1"), List.of("Action 1")));
		HitlWorkflowStatusDto paused = hitlService
				.startWorkflow(new HitlWorkflowRequestDto(docId, "PUBLISH_AUDIT_REPORT", "Check risks"), user);
		assertThat(paused.getStatus()).isEqualTo("PENDING_APPROVAL");
		assertThat(paused.getNextNode()).isEqualTo("human_review");
		assertThat(paused.getRiskLevel()).isEqualTo("MEDIUM");
		when(hitlApprovalRepository.findByThreadIdAndUserId(paused.getThreadId(), 5L))
				.thenReturn(Optional.of(HitlApprovalRequest.builder().threadId(paused.getThreadId()).userId(5L)
						.documentId(docId).actionType("PUBLISH_AUDIT_REPORT").proposedSummary("Audit summary")
						.riskLevel("MEDIUM").status("PENDING_APPROVAL").build()));
		HitlWorkflowStatusDto completed = hitlService.decideWorkflow(paused.getThreadId(),
				new HitlDecisionRequestDto(true, "Approved"), user);
		assertThat(completed.getStatus()).isEqualTo("COMPLETED");
		assertThat(completed.getNextNode()).isEqualTo("END");
		assertThat(completed.getReviewerComment()).isEqualTo("Approved");
	}

	@Test
	void rejectWorkflow_shouldPauseAtHumanReviewThenReject() {
		UUID docId = UUID.randomUUID();
		User user = User.builder().id(5L).username("ramanuj").role(Role.USER).build();
		when(documentAuditService.auditDocument(docId, "Check risks", user))
				.thenReturn(new StructuredAuditDto("Audit summary", "HIGH", List.of("Gap"), List.of("Fix")));
		HitlWorkflowStatusDto paused = hitlService
				.startWorkflow(new HitlWorkflowRequestDto(docId, "PUBLISH_AUDIT_REPORT", "Check risks"), user);
		when(hitlApprovalRepository.findByThreadIdAndUserId(paused.getThreadId(), 5L))
				.thenReturn(Optional.of(HitlApprovalRequest.builder().threadId(paused.getThreadId()).userId(5L)
						.documentId(docId).actionType("PUBLISH_AUDIT_REPORT").proposedSummary("Audit summary")
						.riskLevel("HIGH").status("PENDING_APPROVAL").build()));
		HitlWorkflowStatusDto rejected = hitlService.decideWorkflow(paused.getThreadId(),
				new HitlDecisionRequestDto(false, "Needs edits"), user);
		assertThat(rejected.getStatus()).isEqualTo("REJECTED");
		assertThat(rejected.getNextNode()).isEqualTo("END");
		assertThat(rejected.getReviewerComment()).isEqualTo("Needs edits");
	}
}