package com.ramanuj.docmind.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.CitationDto;

/**
 * Formats retrieved chunks into prompt context, maps {@link CitationDto}s, and
 * builds evaluation metadata for RAG responses.
 */
@Component
public class RagContextAssembler {

	private static final Logger logger = LoggerFactory.getLogger(RagContextAssembler.class);

	public String buildContextString(List<Document> documents) {
		if (documents == null || documents.isEmpty()) {
			return "No relevant uploaded-document context was retrieved.";
		}
		StringBuilder contextBuilder = new StringBuilder();
		boolean firstDocument = true;
		for (Document document : documents) {
			if (document == null || document.getText() == null || document.getText().isBlank()) {
				continue;
			}
			Map<String, Object> metadata = document.getMetadata() != null ? document.getMetadata() : Map.of();
			String fileName = String.valueOf(metadata.getOrDefault("fileName", "Unknown file"));
			Object page = metadata.getOrDefault("pageNumber", "N/A");
			if (!firstDocument) {
				contextBuilder.append("\n\n---\n\n");
			}
			firstDocument = false;
			contextBuilder.append("[Source: ").append(fileName).append(" | Page: ").append(page).append("]\n")
					.append(document.getText());
		}
		if (contextBuilder.length() == 0) {
			return "No relevant uploaded-document context was retrieved.";
		}
		return contextBuilder.toString();
	}

	public CitationDto mapToCitation(Document document) {
		Map<String, Object> metadata = document.getMetadata();
		UUID documentId = null;
		Object rawId = metadata.get("documentId");
		if (rawId != null) {
			try {
				documentId = UUID.fromString(rawId.toString());
			} catch (IllegalArgumentException ex) {
				logger.warn("Invalid documentId in vector metadata");
			}
		}
		Integer chunkIndex = metadata.get("chunkIndex") instanceof Number n ? n.intValue() : null;
		Object rawPage = metadata.getOrDefault("pageNumber", metadata.get("page_number"));
		Integer pageNumber = rawPage instanceof Number n ? n.intValue() : null;
		Double score = metadata.get("distance") instanceof Number n ? 1.0 - n.doubleValue() : null;
		return CitationDto.builder().documentId(documentId)
				.fileName(String.valueOf(metadata.getOrDefault("fileName", "Unknown"))).chunkIndex(chunkIndex)
				.pageNumber(pageNumber).snippet(document.getText()).similarityScore(score).metaData(metadata).build();
	}
	
	public Map<String, Object> buildEvalMetadata(List<Document> retrieved, List<CitationDto> citations, String answer,
			long responseTimeMs) {
		boolean hasGrounding = (retrieved != null && !retrieved.isEmpty()) && (citations != null && !citations.isEmpty());
		return buildEvalMetadata(retrieved, citations, answer, responseTimeMs, hasGrounding);
	}

	public Map<String, Object> buildEvalMetadata(List<Document> retrieved, List<CitationDto> citations, String answer,
			long responseTimeMs, boolean hasGrounding) {
		int retrievedChunks = retrieved != null ? retrieved.size() : 0;
		int citationCount = citations != null ? citations.size() : 0;
		int answerLength = answer != null ? answer.length() : 0;
		return Map.of("retrievedChunkCount", retrievedChunks, "citationCount", citationCount, "hasGrounding",
				hasGrounding, "answerLength", answerLength, "responseTimeMs", responseTimeMs);
	}
}
