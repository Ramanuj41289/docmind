package com.ramanuj.docmind.entity;

/**
 * How a document was split into chunks at indexing time.
 * STANDARD: short documents, app.rag.chunk-size with no overlap.
 * LONG: documents above app.rag.long-document-threshold-tokens, smaller chunks with overlap.
 */
public enum ChunkStrategy {
	STANDARD,
	LONG
}	