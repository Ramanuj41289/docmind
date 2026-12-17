package com.ramanuj.docmind.service;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
/**
 * Default {@link VectorStoreCleanup} backed by PostgreSQL pgvector {@link JdbcTemplate}.
 */
@Service
public class VectorStoreCleanupService implements VectorStoreCleanup {

	private final JdbcTemplate jdbcTemplate;

	@Value("${spring.ai.vectorstore.pgvector.table-name:vector_store}")
	private String vectorTable;

	@Override
	public int deleteByDocumentId(UUID documentId) {
		String sql = "DELETE FROM %s WHERE metadata->>'documentId' = ?".formatted(vectorTable);
		return jdbcTemplate.update(sql, documentId.toString());
	}


	public VectorStoreCleanupService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}
}
