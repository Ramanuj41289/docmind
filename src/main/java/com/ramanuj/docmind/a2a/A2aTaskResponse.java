package com.ramanuj.docmind.a2a;

import java.util.List;
import java.util.Map;

import com.ramanuj.docmind.dto.CitationDto;

public record A2aTaskResponse(
		String taskId,
		String status,
		String skill,
		String agent,
		String message,
		String conversationId,
		List<CitationDto> citations,
		Map<String, Object> metadata) {
}
