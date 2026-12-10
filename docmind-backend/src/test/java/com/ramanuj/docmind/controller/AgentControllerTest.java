package com.ramanuj.docmind.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ramanuj.docmind.dto.DocumentAuditRequestDto;
import com.ramanuj.docmind.dto.HitlDecisionRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowRequestDto;
import com.ramanuj.docmind.dto.HitlWorkflowStatusDto;
import com.ramanuj.docmind.dto.StructuredAuditDto;
import com.ramanuj.docmind.entity.Role;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.GlobalExceptionHandler;
import com.ramanuj.docmind.service.DocumentAuditService;
import com.ramanuj.docmind.service.HitlWorkflowService;

@ExtendWith(MockitoExtension.class)
class AgentControllerTest {

	@Mock
	private DocumentAuditService documentAuditService;

	@Mock
	private HitlWorkflowService hitlWorkflowService;

	@InjectMocks
	private AgentController agentController;
	private MockMvc mockMvc;
	private ObjectMapper objectMapper;
	private User user;
	private Authentication auth;

	@BeforeEach
	void setUp() {
		objectMapper = new ObjectMapper();
		mockMvc = MockMvcBuilders.standaloneSetup(agentController).setControllerAdvice(new GlobalExceptionHandler())
				.build();
		user = User.builder().id(5L).username("ramanuj").role(Role.USER).build();
		auth = new UsernamePasswordAuthenticationToken(user, null, List.of());
	}

	@Test
	void auditDocument_shouldReturnStructuredAudit() throws Exception {
		UUID docId = UUID.randomUUID();
		when(documentAuditService.auditDocument(docId, "Check impact", user))
				.thenReturn(new StructuredAuditDto("Summary", "LOW", List.of("F1"), List.of("A1")));
		mockMvc.perform(post("/api/v1/agent/audit").principal(auth).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(new DocumentAuditRequestDto(docId, "Check impact"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.riskLevel").value("LOW"));
	}

	@Test
	void workflowLifecycle_startPendingDecide_shouldReturnExpectedStates() throws Exception {
		UUID docId = UUID.randomUUID();
		HitlWorkflowStatusDto pending = HitlWorkflowStatusDto.builder().threadId("t-1").documentId(docId)
				.actionType("PUBLISH_AUDIT_REPORT").riskLevel("LOW").status("PENDING_APPROVAL").nextNode("human_review")
				.updatedAt(LocalDateTime.now()).build();
		HitlWorkflowStatusDto completed = HitlWorkflowStatusDto.builder().threadId("t-1").documentId(docId)
				.actionType("PUBLISH_AUDIT_REPORT").riskLevel("LOW").status("COMPLETED").nextNode("END")
				.reviewerComment("Approved").updatedAt(LocalDateTime.now()).build();
		when(hitlWorkflowService.startWorkflow(any(HitlWorkflowRequestDto.class), eq(user))).thenReturn(pending);
		when(hitlWorkflowService.getPendingWorkflows(user)).thenReturn(List.of(pending));
		when(hitlWorkflowService.decideWorkflow(eq("t-1"), any(HitlDecisionRequestDto.class), eq(user)))
				.thenReturn(completed);
		mockMvc.perform(post("/api/v1/agent/workflows/start").principal(auth).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(new HitlWorkflowRequestDto(docId, "PUBLISH_AUDIT_REPORT", "Check"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));
		mockMvc.perform(get("/api/v1/agent/workflows/pending").principal(auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].threadId").value("t-1"));
		mockMvc.perform(
				post("/api/v1/agent/workflows/t-1/decision").principal(auth).contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new HitlDecisionRequestDto(true, "Approved"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
	}
}