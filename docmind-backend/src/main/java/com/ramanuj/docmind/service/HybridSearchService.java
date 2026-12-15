package com.ramanuj.docmind.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
@Service
public class HybridSearchService implements HybridSearch {
	private final JdbcTemplate jdbcTemplate;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${spring.ai.vectorstore.pgvector.table-name:vector_store}")
	private String vectorTable;

	@Override
	public List<Document> keywordSearch(String query, Long userId, String documentId, int limit) {
		String sql = """
				SELECT id::text, content, metadata::text,
				       ts_rank_cd(to_tsvector('english', content), plainto_tsquery('english', ?)) AS rank
				FROM %s
				WHERE to_tsvector('english', content) @@ plainto_tsquery('english', ?)
				  AND metadata->>'userId' = ?
				  %s
				ORDER BY rank DESC
				LIMIT ?
				""".formatted(vectorTable,
				(documentId != null && !documentId.isBlank()) ? "AND metadata->>'documentId' = ?" : "");

		List<Object> params = new ArrayList<>();
		params.add(query);
		params.add(query);
		params.add(String.valueOf(userId));
		if (documentId != null && !documentId.isBlank()) 
			params.add(documentId);
		params.add(limit);
		return jdbcTemplate.query(sql, (rs, _) -> {
			Map<String, Object> meta = parseMetadata(rs.getString("metadata"));
			return new Document(rs.getString("id"), rs.getString("content"), meta);
		}, params.toArray());
	}

	@Override
	public List<Document> reciprocalRankFusion(List<Document> dense, List<Document> sparse, int topK) {
		final int k = 60;
		Map<String, Double> scores = new LinkedHashMap<>();
		Map<String, Document> byKey = new LinkedHashMap<>();
		addRanks(dense, k, scores, byKey);
		addRanks(sparse, k, scores, byKey);
		return scores.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(topK)
				.map(e -> byKey.get(e.getKey())).toList();
	}

	private void addRanks(List<Document> docs, int k, Map<String, Double> scores, Map<String, Document> byKey) {
		for (int i = 0; i < docs.size(); i++) {
			Document d = docs.get(i);
			String key = d.getId() != null ? d.getId() : String.valueOf(d.getText().hashCode());
			byKey.putIfAbsent(key, d);
			scores.put(key, scores.getOrDefault(key, 0.0) + 1.0 / (k + i + 1));
		}
	}

	private Map<String, Object> parseMetadata(String json) {
		try {
			return objectMapper.readValue(json, new TypeReference<>() {
			});
		} catch (Exception e) {
			return Map.of();
		}
	}


	public HybridSearchService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}
}