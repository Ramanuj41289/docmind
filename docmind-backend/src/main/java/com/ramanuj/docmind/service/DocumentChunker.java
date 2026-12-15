package com.ramanuj.docmind.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;
import com.knuddels.jtokkit.api.IntArrayList;
import com.ramanuj.docmind.config.AppProperties;
import com.ramanuj.docmind.entity.ChunkStrategy;

/**
 * Splits parsed documents into chunks, choosing the chunk size by document length.
 * Short documents keep app.rag.chunk-size (unchanged behaviour); long documents use
 * app.rag.long-chunk-size with app.rag.long-chunk-overlap tokens of overlap.
 */
public class DocumentChunker {

	// Same tokenizer as Spring AI's TokenTextSplitter, so token counts match the splitter's chunk sizes
	private static final Encoding ENCODING = Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);

	private final AppProperties.RagProperties rag;

	public DocumentChunker(AppProperties.RagProperties rag) {
		this.rag = rag;
		validate(rag);
	}

	/** Result of chunking, including the strategy chosen, for logging and metadata. */
	public record ChunkingResult(List<Document> chunks, ChunkStrategy strategy, int chunkSize, int overlap, int totalTokens) {
	}

	public ChunkingResult chunk(List<Document> parsedDocs) {
		int totalTokens = countTokens(parsedDocs);

		// Exactly at the threshold stays STANDARD; only longer documents switch to LONG
		boolean isLong = totalTokens > rag.getLongDocumentThresholdTokens();
		ChunkStrategy strategy = isLong ? ChunkStrategy.LONG : ChunkStrategy.STANDARD;
		int chunkSize = isLong ? rag.getLongChunkSize() : rag.getChunkSize();
		int overlap = isLong ? rag.getLongChunkOverlap() : 0;

		TokenTextSplitter splitter = TokenTextSplitter.builder()
				.withChunkSize(chunkSize)
				.withMinChunkSizeChars(rag.getMinChunkSizeChars())
				.withMinChunkLengthToEmbed(rag.getMinChunkLengthToEmbed())
				.withMaxNumChunks(rag.getMaxNumChunks())
				.withKeepSeparator(true)
				.build();

		List<Document> chunks = new ArrayList<>();
		for (Document source : parsedDocs) {
			// Split each parsed page/section on its own so overlap never crosses a page boundary
			List<Document> pieces = splitter.apply(List.of(source));
			for (int i = 0; i < pieces.size(); i++) {
				Document piece = pieces.get(i);
				if (overlap > 0 && i > 0) {
					// Overlap comes from the ORIGINAL previous piece, not the already-overlapped one
					String tail = lastTokens(pieces.get(i - 1).getText(), overlap);
					piece = new Document(tail + " " + piece.getText(), new HashMap<>(piece.getMetadata()));
				}
				chunks.add(piece);
			}
		}
		return new ChunkingResult(chunks, strategy, chunkSize, overlap, totalTokens);
	}

	/** Total tokens of all readable text; blank or non-text documents count as 0. */
	public int countTokens(List<Document> docs) {
		int total = 0;
		for (Document doc : docs) {
			String text = doc.getText();
			if (text != null && !text.isBlank()) {
				total += ENCODING.countTokens(text);
			}
		}
		return total;
	}

	/** The last {@code count} tokens of {@code text}, decoded back to a string (the whole text if shorter). */
	String lastTokens(String text, int count) {
		IntArrayList tokens = ENCODING.encode(text);
		int from = Math.max(0, tokens.size() - count);
		IntArrayList tail = new IntArrayList();
		for (int t = from; t < tokens.size(); t++) {
			tail.add(tokens.get(t));
		}
		return ENCODING.decode(tail).strip();
	}

	// Fail fast at startup on a bad configuration instead of producing broken chunks later
	private static void validate(AppProperties.RagProperties rag) {
		if (rag.getChunkSize() <= 0 || rag.getLongChunkSize() <= 0) {
			throw new IllegalStateException("app.rag.chunk-size and app.rag.long-chunk-size must be greater than 0");
		}
		if (rag.getLongChunkOverlap() < 0 || rag.getLongChunkOverlap() >= rag.getLongChunkSize()) {
			throw new IllegalStateException("app.rag.long-chunk-overlap must be >= 0 and smaller than app.rag.long-chunk-size");
		}
		if (rag.getLongDocumentThresholdTokens() <= 0) {
			throw new IllegalStateException("app.rag.long-document-threshold-tokens must be greater than 0");
		}
	}
}