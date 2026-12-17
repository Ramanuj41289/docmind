package com.ramanuj.docmind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.entity.ChunkStrategy;

class DocumentChunkerTest {

	private static AppProperties.RagProperties rag(int threshold, int longChunkSize, int overlap) {
		AppProperties.RagProperties rag = new AppProperties.RagProperties();
		rag.setChunkSize(700);
		rag.setMinChunkSizeChars(100);
		rag.setMinChunkLengthToEmbed(5);
		rag.setMaxNumChunks(10000);
		rag.setLongDocumentThresholdTokens(threshold);
		rag.setLongChunkSize(longChunkSize);
		rag.setLongChunkOverlap(overlap);
		return rag;
	}

	private static String text(int words) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < words; i++) {
			sb.append("word").append(i).append(' ');
		}
		return sb.toString();
	}

	@Test
	void shortDocument_usesStandardStrategyWithoutOverlap() {
		DocumentChunker chunker = new DocumentChunker(rag(8000, 350, 80));

		DocumentChunker.ChunkingResult result = chunker.chunk(List.of(new Document(text(200))));

		assertEquals(ChunkStrategy.STANDARD, result.strategy());
		assertEquals(700, result.chunkSize());
		assertEquals(0, result.overlap());
	}

	@Test
	void documentExactlyAtThreshold_staysStandard_oneTokenOver_isLong() {
		List<Document> docs = List.of(new Document(text(500)));
		int tokens = new DocumentChunker(rag(8000, 350, 80)).countTokens(docs);

		assertEquals(ChunkStrategy.STANDARD, new DocumentChunker(rag(tokens, 350, 80)).chunk(docs).strategy());
		assertEquals(ChunkStrategy.LONG, new DocumentChunker(rag(tokens - 1, 350, 80)).chunk(docs).strategy());
	}

	@Test
	void longDocument_chunksStayWithinSizePlusOverlap() {
		DocumentChunker chunker = new DocumentChunker(rag(1000, 350, 80));

		DocumentChunker.ChunkingResult result = chunker.chunk(List.of(new Document(text(4000))));

		assertEquals(ChunkStrategy.LONG, result.strategy());
		assertTrue(result.chunks().size() > 1);
		for (Document chunk : result.chunks()) {
			int tokens = chunker.countTokens(List.of(chunk));
			// small tolerance for the joining space and re-tokenisation at the boundary
			assertTrue(tokens <= 350 + 80 + 5, "chunk too large: " + tokens + " tokens");
		}
	}

	@Test
	void longDocument_eachChunkStartsWithTailOfPreviousChunk_firstChunkHasNoOverlap() {
		List<Document> docs = List.of(new Document(text(4000)));
		DocumentChunker plain = new DocumentChunker(rag(1000, 350, 0));
		DocumentChunker overlapped = new DocumentChunker(rag(1000, 350, 80));

		List<Document> noOverlap = plain.chunk(docs).chunks();
		List<Document> withOverlap = overlapped.chunk(docs).chunks();

		assertEquals(noOverlap.size(), withOverlap.size());
		assertEquals(noOverlap.get(0).getText(), withOverlap.get(0).getText());
		for (int i = 1; i < noOverlap.size(); i++) {
			String expected = overlapped.lastTokens(noOverlap.get(i - 1).getText(), 80) + " " + noOverlap.get(i).getText();
			assertEquals(expected, withOverlap.get(i).getText(), "chunk " + i);
		}
	}

	@Test
	void overlap_doesNotCrossPageBoundary() {
		List<Document> docs = List.of(
				new Document(text(2000), Map.of("page_number", 1)),
				new Document(text(2000), Map.of("page_number", 2)));
		List<Document> noOverlap = new DocumentChunker(rag(1000, 350, 0)).chunk(docs).chunks();
		List<Document> withOverlap = new DocumentChunker(rag(1000, 350, 80)).chunk(docs).chunks();

		int firstOfPage2 = -1;
		for (int i = 0; i < withOverlap.size(); i++) {
			if (Integer.valueOf(2).equals(withOverlap.get(i).getMetadata().get("page_number"))) {
				firstOfPage2 = i;
				break;
			}
		}
		assertTrue(firstOfPage2 > 0);
		assertEquals(noOverlap.get(firstOfPage2).getText(), withOverlap.get(firstOfPage2).getText());
	}

	@Test
	void overlapNotSmallerThanChunkSize_failsFast() {
		assertThrows(IllegalStateException.class, () -> new DocumentChunker(rag(8000, 350, 350)));
	}

	@Test
	void nonPositiveThreshold_failsFast() {
		assertThrows(IllegalStateException.class, () -> new DocumentChunker(rag(0, 350, 80)));
	}
	
	@Test
	void normalizeWhitespace_collapsesLayoutPaddingButKeepsLineStructure() {
		String raw = "Ecommerce     Application        \n\n\n\n   1.  Requirement\u00A0\u00A0Analysis   \r\n  next";

		assertEquals("Ecommerce Application\n\n1. Requirement Analysis\nnext", DocumentChunker.normalizeWhitespace(raw));
		assertEquals("", DocumentChunker.normalizeWhitespace(null));
	}
}
