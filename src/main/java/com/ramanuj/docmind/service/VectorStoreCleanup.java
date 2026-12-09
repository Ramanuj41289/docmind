package com.ramanuj.docmind.service;

import java.util.UUID;

/**
 * Deletes indexed vector chunks associated with a document.
 */
public interface VectorStoreCleanup {

	int deleteByDocumentId(UUID documentId);
}
