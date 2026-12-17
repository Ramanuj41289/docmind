package com.ramanuj.docmind.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.entity.DocumentMetadata;
import com.ramanuj.docmind.entity.DocumentStatus;
import com.ramanuj.docmind.exception.DocumentProcessingException;
import com.ramanuj.docmind.repository.DocumentMetadataRepository;
@Service
public class DocumentIngestionService {
	private static final Logger logger = LoggerFactory.getLogger(DocumentIngestionService.class);
	private final VectorStore vectorStore;
	private final DocumentMetadataRepository documentMetadataRepository;
	
	// Chooses STANDARD or LONG chunking by document length (built from app.rag settings)
	private final DocumentChunker chunker;
	
	@Transactional
	public int ingest(DocumentMetadata metadata, List<Document> parsedDocs) {
		if (metadata == null || metadata.getId() == null) {
			throw new IllegalArgumentException("Document metadata is required");
		}
		if (parsedDocs == null || parsedDocs.isEmpty()) {
			throw new DocumentProcessingException("No readable content found");
		}
		if (metadata.getUser() == null || metadata.getUser().getId() == null) {
			throw new DocumentProcessingException("Document owner is missing");
		}
		UUID documentId = metadata.getId();
		try {
			// Added structured logging for key operations
			logger.info("Starting document ingestion for documentId={}, userId={}", metadata.getId(), metadata.getUser().getId());
			metadata.setStatus(DocumentStatus.PROCESSING);
			metadata.setTotalPages(parsedDocs.size());
			DocumentChunker.ChunkingResult chunking = chunker.chunk(parsedDocs);
			List<Document> chunks = chunking.chunks();
			logger.info("Chunking documentId={}: totalTokens={}, strategy={}, chunkSize={}, overlap={}, chunks={}",
					documentId, chunking.totalTokens(), chunking.strategy(), chunking.chunkSize(), chunking.overlap(), chunks.size());
			if (chunks.isEmpty()) {
				throw new DocumentProcessingException("Document appears to be empty or unscannable");
			}
			List<Document> enrichedChunks = new ArrayList<>(chunks.size());
			for (int i = 0; i < chunks.size(); i++) {
				Document chunk = chunks.get(i);
				Map<String, Object> metadataMap = new HashMap<>(chunk.getMetadata());
				metadataMap.put("userId", metadata.getUser().getId().toString());
				metadataMap.put("documentId", documentId.toString());
				metadataMap.put("fileName", metadata.getFilename());
				metadataMap.put("contentType", metadata.getContentType());
				metadataMap.put("chunkIndex", i);
				metadataMap.put("chunkStrategy", chunking.strategy().name());
				metadataMap.put("chunkSize", chunking.chunkSize());
				Object pageNumber = metadataMap.get("page_number");
				if (pageNumber == null) {
					pageNumber = metadataMap.get("pageNumber");
				}
				if (pageNumber != null) {
					metadataMap.put("pageNumber", pageNumber);
				}
				enrichedChunks.add(new Document(chunk.getText(), metadataMap));
			}
			vectorStore.add(enrichedChunks);
			metadata.setStatus(DocumentStatus.INDEXED);
			metadata.setTotalChunks(enrichedChunks.size());
			metadata.setChunkStrategy(chunking.strategy());
			metadata.setErrorMessage(null);
			metadata.setUpdatedAt(Instant.now());
			documentMetadataRepository.save(metadata);
			logger.info("Document ingestion completed for documentId={}, userId={}, totalChunks={}", metadata.getId(), metadata.getUser().getId(), enrichedChunks.size());
			return enrichedChunks.size();
		}
		catch (DocumentProcessingException ex) {
			throw ex;
		}
		catch (Exception ex) {
			logger.error("Document ingestion failed: documentId={}, userId={}", metadata.getId(), metadata.getUser().getId(), ex);
			metadata.setStatus(DocumentStatus.FAILED);
			metadata.setErrorMessage("Document indexing failed");
			metadata.setUpdatedAt(Instant.now());
			documentMetadataRepository.save(metadata);
			throw new DocumentProcessingException("Failed to index document", ex);
		}
	}


	public DocumentIngestionService(VectorStore vectorStore, DocumentMetadataRepository documentMetadataRepository, AppProperties appProperties) {
		this.vectorStore = vectorStore;
		this.documentMetadataRepository = documentMetadataRepository;
		this.chunker = new DocumentChunker(appProperties.getRag());
	}
}