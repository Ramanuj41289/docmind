package com.ramanuj.docmind.a2a;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ramanuj.docmind.entity.User;
import com.ramanuj.docmind.service.GuardrailService;
@Service
public class A2aOrchestratorService {

	private final List<A2aSkillHandler> skillHandlers;

	private final GuardrailService guardrailService;

	public List<Map<String, Object>> getSkillDescriptors() {
		return skillHandlers.stream().map(handler -> handler.descriptor()).toList();
	}

	public A2aTaskResponse executeTask(A2aTaskRequest request, User user) {
		String taskId = request.taskId() != null && !request.taskId().isBlank() ? request.taskId()
				: UUID.randomUUID().toString();
		String skill = request.skill() != null && !request.skill().isBlank()
				? request.skill().trim().toLowerCase(Locale.ROOT)
				: "document-qa";
		String sanitizedInput = guardrailService.validateAndSanitizeInput(request.message());
		A2aSkillHandler handler = skillHandlers.stream().filter(h -> h.skillId().equalsIgnoreCase(skill)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unsupported A2A skill: " + skill));
		return handler.execute(taskId, request, sanitizedInput, user);
	}


	public A2aOrchestratorService(List<A2aSkillHandler> skillHandlers, GuardrailService guardrailService) {
		this.skillHandlers = skillHandlers;
		this.guardrailService = guardrailService;
	}
}
