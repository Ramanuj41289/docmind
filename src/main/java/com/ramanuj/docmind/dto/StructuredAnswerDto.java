package com.ramanuj.docmind.dto;

import java.util.List;

public record StructuredAnswerDto(String answer, double confidence, List<String> keyPoints, List<String> sourceFiles) {
	
}