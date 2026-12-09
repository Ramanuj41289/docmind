package com.ramanuj.docmind.a2a;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ramanuj.docmind.entity.Role;
import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
class A2aControllerTest {

	@Mock
	private A2aOrchestratorService orchestratorService;

	@InjectMocks
	private A2aController a2aController;

	private MockMvc mockMvc;
	private User user;
	private Authentication authentication;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(a2aController)
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
		user = User.builder().id(1L).username("testuser").email("test@example.com").password("pw").role(Role.USER).build();
		authentication = new UsernamePasswordAuthenticationToken(
				user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
	}

	@Test
	void getAgentCard_shouldReturnDiscoveryMetadata() throws Exception {
		when(orchestratorService.getSkillDescriptors()).thenReturn(List.of(
				Map.of("id", "document-qa", "name", "Document Q&A"),
				Map.of("id", "semantic-search", "name", "Semantic Search"),
				Map.of("id", "conversation-compact", "name", "Compact Conversation")));
		mockMvc.perform(get("/.well-known/agent.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("DocMind Document Intelligence Agent"))
				.andExpect(jsonPath("$.endpoints.mcp").value("/mcp"))
				.andExpect(jsonPath("$.skills.length()").value(3));
	}

	@Test
	void executeTask_shouldReturnCompletedResponse() throws Exception {
		A2aTaskResponse response = new A2aTaskResponse(
				"task-1",
				"COMPLETED",
				"document-qa",
				"docmind-orchestrator",
				"Grounded answer",
				"conv-1",
				List.of(),
				Map.of());
		when(orchestratorService.executeTask(any(A2aTaskRequest.class), eq(user))).thenReturn(response);

		String body = """
				{
				  "taskId": "task-1",
				  "skill": "document-qa",
				  "message": "Summarize risks",
				  "conversationId": "conv-1"
				}
				""";

		mockMvc.perform(post("/api/v1/a2a/tasks")
						.principal(authentication)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("COMPLETED"))
				.andExpect(jsonPath("$.data.message").value("Grounded answer"));
	}

	@Test
	void executeTask_shouldRejectUnauthenticatedRequest() throws Exception {
		mockMvc.perform(post("/api/v1/a2a/tasks")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"message\": \"Hello\"}"))
				.andExpect(status().isForbidden());
	}
}
