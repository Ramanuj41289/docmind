package com.ramanuj.docmind.a2a;

import java.util.Map;

import com.ramanuj.docmind.entity.User;

/**
 * Strategy interface for an A2A skill handled by {@link A2aOrchestratorService}.
 */
public interface A2aSkillHandler {

	String AGENT_NAME = "docmind-orchestrator";

	String skillId();

	Map<String, Object> descriptor();

	A2aTaskResponse execute(String taskId, A2aTaskRequest request, String sanitizedInput, User user);
}
